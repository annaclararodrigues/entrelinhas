import { TestBed } from '@angular/core/testing';
import { Observable, of, throwError } from 'rxjs';
import { HealthResponse, HealthService } from '../../core/health/health.service';
import { Home } from './home';

describe('Home', () => {
  function render(check: () => Observable<HealthResponse>) {
    TestBed.configureTestingModule({
      imports: [Home],
      providers: [{ provide: HealthService, useValue: { check } }],
    });
    const fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  const statusText = (page: HTMLElement) =>
    page.querySelector('[data-testid="api-status"]')?.textContent;

  it('should show that the API is up', () => {
    const page = render(() => of({ status: 'UP' }));
    expect(statusText(page)).toContain('API no ar');
  });

  it('should show a friendly message and a retry button when the API is down', () => {
    const page = render(() => throwError(() => new Error('connection refused')));
    expect(statusText(page)).toContain('Não foi possível conectar à API');
    expect(page.querySelector('button')?.textContent).toContain('Tentar novamente');
  });
});
