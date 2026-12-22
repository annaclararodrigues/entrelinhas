import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService, REFRESH_RETRY_DELAY_MS } from './auth.service';
import { AUTH_URL, UNAUTHORIZED, sessionWith } from './auth.testing';

describe('AuthService', () => {
  const credentials = { email: 'anna@example.com', password: 'cafe com leite na varanda' };
  const ignoreError = { error: () => undefined };

  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    vi.useRealTimers();
  });

  function logIn(token = 'token-1'): void {
    auth.login(credentials).subscribe();
    http.expectOne(`${AUTH_URL}/login`).flush(sessionWith(token));
  }

  it('should start logged out', () => {
    expect(auth.isLoggedIn()).toBe(false);
    expect(auth.reader()).toBeNull();
    expect(auth.accessToken()).toBeNull();
  });

  it('should keep the reader and the token after login', () => {
    auth.login(credentials).subscribe();
    const request = http.expectOne(`${AUTH_URL}/login`);
    expect(request.request.body).toEqual(credentials);
    request.flush(sessionWith('token-1'));

    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.reader()?.name).toBe('Anna');
    expect(auth.accessToken()).toBe('token-1');
  });

  it('should be logged in right after registering (RN05)', () => {
    const registration = { name: 'Anna', ...credentials };
    auth.register(registration).subscribe();
    const request = http.expectOne(`${AUTH_URL}/register`);
    expect(request.request.body).toEqual(registration);
    request.flush(sessionWith('token-1'), { status: 201, statusText: 'Created' });

    expect(auth.isLoggedIn()).toBe(true);
  });

  it('should not write the session to browser storage', () => {
    logIn();

    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });

  it('should recover the session with the cookie (RN07)', () => {
    auth.refresh().subscribe();
    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-2'));

    expect(auth.accessToken()).toBe('token-2');
  });

  it('should share one refresh among simultaneous callers', () => {
    const tokens: string[] = [];
    auth.refresh().subscribe((session) => tokens.push(session.accessToken));
    auth.refresh().subscribe((session) => tokens.push(session.accessToken));
    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-2'));

    expect(tokens).toEqual(['token-2', 'token-2']);

    auth.refresh().subscribe();
    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-3'));
    expect(auth.accessToken()).toBe('token-3');
  });

  it('should finish the refresh even if the caller gives up', () => {
    auth.refresh().subscribe().unsubscribe();
    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-2'));

    expect(auth.accessToken()).toBe('token-2');
  });

  it('should try again after a 401, when another tab refreshed first (RN09)', () => {
    logIn();
    auth.refresh().subscribe();
    http.expectOne(`${AUTH_URL}/refresh`).flush(null, UNAUTHORIZED);
    expect(auth.isLoggedIn()).toBe(true);

    vi.advanceTimersByTime(REFRESH_RETRY_DELAY_MS);
    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-2'));

    expect(auth.accessToken()).toBe('token-2');
  });

  it('should clear the session after the second 401', () => {
    logIn();
    const onError = vi.fn();
    auth.refresh().subscribe({ error: onError });
    http.expectOne(`${AUTH_URL}/refresh`).flush(null, UNAUTHORIZED);
    vi.advanceTimersByTime(REFRESH_RETRY_DELAY_MS);
    http.expectOne(`${AUTH_URL}/refresh`).flush(null, UNAUTHORIZED);

    expect(onError).toHaveBeenCalledOnce();
    expect(auth.isLoggedIn()).toBe(false);
  });

  it('should keep the session when the API is unreachable', () => {
    logIn();
    const onError = vi.fn();
    auth.refresh().subscribe({ error: onError });
    http.expectOne(`${AUTH_URL}/refresh`).error(new ProgressEvent('error'));
    vi.advanceTimersByTime(REFRESH_RETRY_DELAY_MS);

    expect(onError).toHaveBeenCalledOnce();
    expect(auth.isLoggedIn()).toBe(true);
  });

  it('should clear the session on logout (RN10)', () => {
    logIn();
    auth.logout().subscribe();
    http.expectOne(`${AUTH_URL}/logout`).flush(null, { status: 204, statusText: 'No Content' });

    expect(auth.isLoggedIn()).toBe(false);
  });

  it('should stay logged in when the logout does not reach the API', () => {
    logIn();
    const onError = vi.fn();
    auth.logout().subscribe({ error: onError });
    http.expectOne(`${AUTH_URL}/logout`).error(new ProgressEvent('error'));

    expect(onError).toHaveBeenCalledOnce();
    expect(auth.isLoggedIn()).toBe(true);
  });

  it('should log out only after a running refresh, so it cannot bring the session back', () => {
    logIn();
    auth.refresh().subscribe();
    auth.logout().subscribe();
    http.expectNone(`${AUTH_URL}/logout`);

    http.expectOne(`${AUTH_URL}/refresh`).flush(sessionWith('token-2'));
    http.expectOne(`${AUTH_URL}/logout`).flush(null, { status: 204, statusText: 'No Content' });

    expect(auth.isLoggedIn()).toBe(false);
  });

  it('should log in only after a running refresh, so its failure cannot undo the login', () => {
    auth.refresh().subscribe(ignoreError);
    auth.login(credentials).subscribe();
    http.expectOne(`${AUTH_URL}/refresh`).flush(null, UNAUTHORIZED);
    vi.advanceTimersByTime(REFRESH_RETRY_DELAY_MS);
    http.expectNone(`${AUTH_URL}/login`);
    http.expectOne(`${AUTH_URL}/refresh`).flush(null, UNAUTHORIZED);

    http.expectOne(`${AUTH_URL}/login`).flush(sessionWith('token-1'));

    expect(auth.accessToken()).toBe('token-1');
  });
});
