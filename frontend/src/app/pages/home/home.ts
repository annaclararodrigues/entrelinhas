import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { HealthService } from '../../core/health/health.service';

type ApiStatus = 'loading' | 'up' | 'down';

@Component({
  selector: 'app-home',
  imports: [MatButtonModule, MatCardModule, MatIconModule, MatProgressSpinnerModule],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home implements OnInit {
  private readonly healthService = inject(HealthService);

  protected readonly status = signal<ApiStatus>('loading');

  ngOnInit(): void {
    this.checkApi();
  }

  protected checkApi(): void {
    this.status.set('loading');
    this.healthService.check().subscribe({
      next: (response) => this.status.set(response.status === 'UP' ? 'up' : 'down'),
      error: () => this.status.set('down'),
    });
  }
}
