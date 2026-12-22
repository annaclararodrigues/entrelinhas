import { HttpClient, HttpContext, HttpContextToken, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import {
  Observable,
  catchError,
  concatMap,
  defer,
  finalize,
  of,
  retry,
  shareReplay,
  tap,
  throwError,
  timer,
} from 'rxjs';
import { environment } from '../../../environments/environment';
import { LoginRequest, RegisterRequest, Session } from './auth.models';

/** Marks the calls that manage the session: no access token, and a 401 is a final answer. */
export const MANAGES_SESSION = new HttpContextToken(() => false);

// Another tab may have just refreshed: gives its new cookie time to arrive
export const REFRESH_RETRY_DELAY_MS = 300;

export const isUnauthorized = (error: unknown): boolean =>
  error instanceof HttpErrorResponse && error.status === 401;

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  // In memory only, never in browser storage (ADR 005)
  private readonly session = signal<Session | null>(null);
  private refreshing: Observable<Session> | null = null;

  readonly reader = computed(() => this.session()?.reader ?? null);
  readonly accessToken = computed(() => this.session()?.accessToken ?? null);
  readonly isLoggedIn = computed(() => this.session() !== null);

  register(request: RegisterRequest): Observable<Session> {
    return this.startSession('register', request);
  }

  login(request: LoginRequest): Observable<Session> {
    return this.startSession('login', request);
  }

  refresh(): Observable<Session> {
    this.refreshing ??= this.post<Session>('refresh').pipe(
      retry({
        count: 1,
        delay: (error) =>
          isUnauthorized(error) ? timer(REFRESH_RETRY_DELAY_MS) : throwError(() => error),
      }),
      tap({
        next: (session) => this.session.set(session),
        // Other failures do not end the session: the API may just be unreachable
        error: (error) => {
          if (isUnauthorized(error)) {
            this.session.set(null);
          }
        },
      }),
      finalize(() => (this.refreshing = null)),
      // Runs to the end even if every caller gives up: the server has already replaced the token
      shareReplay(1),
    );
    return this.refreshing;
  }

  logout(): Observable<void> {
    return this.afterRefresh(this.post<void>('logout')).pipe(tap(() => this.session.set(null)));
  }

  private startSession(path: string, body: LoginRequest | RegisterRequest): Observable<Session> {
    return this.afterRefresh(this.post<Session>(path, body)).pipe(
      tap((session) => this.session.set(session)),
    );
  }

  // Overlapping calls would write the same cookie and session: a late refresh could undo a login or
  // bring back a closed session
  private afterRefresh<T>(request: Observable<T>): Observable<T> {
    return defer(() =>
      this.refreshing
        ? this.refreshing.pipe(
            catchError(() => of(null)),
            concatMap(() => request),
          )
        : request,
    );
  }

  private post<T>(path: string, body: unknown = null): Observable<T> {
    return this.http.post<T>(`${environment.apiUrl}/auth/${path}`, body, {
      context: new HttpContext().set(MANAGES_SESSION, true),
    });
  }
}
