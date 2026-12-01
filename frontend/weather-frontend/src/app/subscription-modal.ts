
/*
 * subscription-modal.ts
 *
 * Handles the email subscription popup for the
 * USI Weather App. Allows users to subscribe to
 * weather alerts, construction updates, or both.
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with the Angular form.
 */

import {
  Component,
  EventEmitter,
  HostListener,
  Output,
  inject,
  signal
} from '@angular/core';

import { FormsModule } from '@angular/forms';
import {HttpClient, HttpErrorResponse} from '@angular/common/http';
import { timeout } from 'rxjs';
import { NOTIFICATIONS_API_URL } from './subscription-api';

@Component({
  selector: 'app-subscription-modal',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './subscription-modal.html',
  styleUrl: './subscription-modal.css'
})
export class SubscriptionModalComponent {

  // Tells the weather dashboard to close the popup
  @Output() closed = new EventEmitter<void>();

  private readonly http = inject(HttpClient);

  // Information entered into the signup form
  email = '';
  weatherAlerts = true;
  constructionAlerts = true;

  // Tracks the current state of the form
  readonly submitting = signal(false);
  readonly submitted = signal(false);
  readonly error = signal('');

  // Allows the Escape key to close the popup
  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (!this.submitting()) {
      this.closed.emit();
    }
  }

  // Closes the popup
  dismiss(): void {
    if (!this.submitting()) {
      this.closed.emit();
    }
  }

  // Submits the subscription request to Spring Boot
  submit(): void {

    const email = this.email.trim();

    // Prevent duplicate submissions
    if (this.submitting() || this.submitted()) {
      return;
    }

    // Validate email address
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      this.error.set('Enter a valid email address.');
      return;
    }

    // Require at least one notification category
    if (!this.weatherAlerts && !this.constructionAlerts) {
      this.error.set(
        'Choose at least one type of notification.'
      );
      return;
    }

    this.error.set('');
    this.submitting.set(true);

    // Send email and notification preferences to the backend
    this.http.post<{ message: string }>(
      `${NOTIFICATIONS_API_URL}/subscribe`,
      {
        email,
        weatherAlerts: this.weatherAlerts,
        constructionAlerts: this.constructionAlerts
      }
    )
    .pipe(timeout(15000))
    .subscribe({

      next: () => {
        this.submitting.set(false);
        this.submitted.set(true);
      },

      error: (err: HttpErrorResponse) => {
        this.submitting.set(false);

        if (err.status === 0) {
          this.error.set('Cannot connect to the backend. Make sure Spring Boot is running.');
        } else if (err.status === 400) {
          this.error.set('Check your email and notification preferences.');
        } else {
          this.error.set('Subscription request failed. Please try again.');
        }
      }
    });
  }
}
