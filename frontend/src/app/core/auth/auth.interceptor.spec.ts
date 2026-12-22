import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { authInterceptor } from './auth.interceptor';
import { AuthService, REFRESH_RETRY_DELAY_MS } from './auth.service';
import { AUTH_URL, UNAUTHORIZED, sessionWith } from './auth.testing';

describe('authInterceptor', () => {
  let client: HttpClient;
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    client = TestBed.inject(HttpClient);
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    vi.useRealTimers();
  });

  function logIn(): void {
    auth.login({ email: 'anna@example.com', password: 'cafe com leite na varanda' }).subscribe();
    http.expectOne(`${AUTH_URL}/login`).flush(sessionWith('token-1'));
  }

  const expectWithToken = (url: string, token: string | null) => {
    const request = http.expectOne(url);
    expect(request.request.headers.get('Authorization')).toBe(token && `Bearer ${token}`);
    return request;
  };

  it('should send the access token to the API', () => {
    logIn();
    client.get('/api/readers/me').subscribe();

    expectWithToken('/api/readers/me', 'token-1').flush({});
  });

  it('should send no token when logged out', () => {
    client.get('/api/health').subscribe();

    expectWithToken('/api/health', null).flush({});
  });

  it('should never send the token to another address', () => {
    logIn();
    for (const url of ['https://books.example.com/api/search', '/apiary/list']) {
      client.get(url).subscribe();
      expectWithToken(url, null).flush({});
    }
  });

  it('should send the token to the auth routes that need it', () => {
    logIn();
    client.post('/api/auth/email-verification', null).subscribe();

    expectWithToken('/api/auth/email-verification', 'token-1').flush(null);
  });

  it('should renew the token on a 401 and repeat the request (RN07)', () => {
    logIn();
    const onNext = vi.fn();
    client.post('/api/books', { title: 'Torto Arado' }).subscribe(onNext);
    expectWithToken('/api/books', 'token-1').flush(null, UNAUTHORIZED);
    expectWithToken(`${AUTH_URL}/refresh`, null).flush(sessionWith('token-2'));

    const repeated = expectWithToken('/api/books', 'token-2');
    expect(repeated.request.body).toEqual({ title: 'Torto Arado' });
    repeated.flush({ id: 1 });

    expect(onNext).toHaveBeenCalledExactlyOnceWith({ id: 1 });
  });

  it('should renew once for several requests that fail together', () => {
    logIn();
    const urls = ['/api/a', '/api/b', '/api/c'];
    urls.forEach((url) => client.get(url).subscribe());
    urls.forEach((url) => expectWithToken(url, 'token-1').flush(null, UNAUTHORIZED));

    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-2'));

    urls.forEach((url) => expectWithToken(url, 'token-2').flush({}));
  });

  it('should reuse the new token when the 401 arrives after the renewal', () => {
    logIn();
    client.get('/api/fast').subscribe();
    client.get('/api/slow').subscribe();
    const slow = expectWithToken('/api/slow', 'token-1');
    expectWithToken('/api/fast', 'token-1').flush(null, UNAUTHORIZED);
    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-2'));
    expectWithToken('/api/fast', 'token-2').flush({});

    slow.flush(null, UNAUTHORIZED);

    http.expectNone(`${AUTH_URL}/refresh`);
    expectWithToken('/api/slow', 'token-2').flush({});
  });

  it('should fail and clear the session when it cannot be renewed', () => {
    logIn();
    const onError = vi.fn();
    client.get('/api/readers/me').subscribe({ error: onError });
    expectWithToken('/api/readers/me', 'token-1').flush(null, UNAUTHORIZED);
    http.expectOne(`${AUTH_URL}/refresh`).flush(null, UNAUTHORIZED);
    vi.advanceTimersByTime(REFRESH_RETRY_DELAY_MS);
    http.expectOne(`${AUTH_URL}/refresh`).flush(null, UNAUTHORIZED);

    expect(onError).toHaveBeenCalledOnce();
    expect(auth.isLoggedIn()).toBe(false);
  });

  it('should not loop when the repeated request also gets a 401', () => {
    logIn();
    const onError = vi.fn();
    client.get('/api/readers/me').subscribe({ error: onError });
    expectWithToken('/api/readers/me', 'token-1').flush(null, UNAUTHORIZED);
    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-2'));
    expectWithToken('/api/readers/me', 'token-2').flush(null, UNAUTHORIZED);

    expect(onError).toHaveBeenCalledOnce();
  });

  it('should not try to renew when the password is wrong (RN06)', () => {
    const onError = vi.fn();
    auth.login({ email: 'anna@example.com', password: 'wrong' }).subscribe({ error: onError });
    http.expectOne(`${AUTH_URL}/login`).flush({ code: 'INVALID_CREDENTIALS' }, UNAUTHORIZED);

    expect(onError.mock.calls[0][0].error.code).toBe('INVALID_CREDENTIALS');
  });

  it('should pass other errors through', () => {
    logIn();
    const onError = vi.fn();
    client.get('/api/a').subscribe({ error: onError });
    http.expectOne('/api/a').flush(null, { status: 500, statusText: 'Server Error' });

    expect(onError.mock.calls[0][0].status).toBe(500);
  });
});
