
/*
 * subscription-action.ts
 *
 * Handles email verification and unsubscribe requests
 * using the existing Spring Boot notification endpoints.
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with routing and token handling.
 */

import {Component, OnInit, inject, signal} from '@angular/core';
import {ActivatedRoute, RouterLink} from '@angular/router';
import {HttpClient, HttpErrorResponse} from '@angular/common/http';
import { timeout } from 'rxjs';
import { NOTIFICATIONS_API_URL } from './subscription-api';

@Component({
  selector: 'app-subscription-action',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './subscription-action.html',
  styleUrl: './subscription-action.css'
})
export class SubscriptionActionComponent implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly http = inject(HttpClient);

  action: 'verify' | 'unsubscribe' = 'verify';

  private token = '';

  readonly processing = signal(false);
  readonly complete = signal(false);
  readonly error = signal('');

  // Read the page action and email token from the URL
  ngOnInit(): void {

    this.action =
      this.route.snapshot.data['action'] === 'unsubscribe'
        ? 'unsubscribe'
        : 'verify';

    this.token =
      this.route.snapshot.queryParamMap.get('token') ?? '';

    if (!this.token) {
      this.error.set('The link is missing its token. Use the complete link from your email.');
    }
  }

  tokenAvailable(): boolean {
    return this.token.length > 0;
  }

  // Submit verification or unsubscribe request
  confirm(): void {

    if (!this.token || this.processing() || this.complete()) {
      return;
    }

    this.processing.set(true);
    this.error.set('');

    this.http.post<{ message: string }>(
      `${NOTIFICATIONS_API_URL}/${this.action}`,
      {
        token: this.token
      }
    )
    .pipe(timeout(15000))
    .subscribe({

      next: () => {
        this.processing.set(false);
        this.complete.set(true);
      },

      error: (err: HttpErrorResponse) => {
        this.processing.set(false);

        if (err.status === 0) {
          this.error.set('Cannot connect to Spring Boot. Start the backend and try again.');
        } else if (err.status === 400) {
          this.error.set('This link is invalid, expired, or has already been used.');
        } else {
          this.error.set('Unable to complete your request. Please try again.');
        }
      }
    });
  }
}
