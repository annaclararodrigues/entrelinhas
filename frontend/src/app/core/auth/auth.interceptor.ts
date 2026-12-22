import { HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, concatMap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService, MANAGES_SESSION, isUnauthorized } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(`${environment.apiUrl}/`) || request.context.get(MANAGES_SESSION)) {
    return next(request);
  }

  const auth = inject(AuthService);
  const tokenSent = auth.accessToken();

  return next(withToken(request, tokenSent)).pipe(
    catchError((error) => {
      if (!isUnauthorized(error)) {
        return throwError(() => error);
      }
      const currentToken = auth.accessToken();
      if (currentToken && currentToken !== tokenSent) {
        // Another request has already renewed it
        return next(withToken(request, currentToken));
      }
      return auth
        .refresh()
        .pipe(concatMap((session) => next(withToken(request, session.accessToken))));
    }),
  );
};

function withToken(request: HttpRequest<unknown>, token: string | null): HttpRequest<unknown> {
  return token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;
}
