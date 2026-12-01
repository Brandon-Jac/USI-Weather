import { Routes } from '@angular/router';
import { WeatherDashboard } from './weather-dashboard';
import {SubscriptionActionComponent} from './subscription-action';

export const routes: Routes = [
     // Main weather dashboard
  {
    path: '',
    component: WeatherDashboard,
    pathMatch: 'full'
  },

  // Email verification page
  {
    path: 'verify',
    component: SubscriptionActionComponent,
    data: { action: 'verify' }
  },

  // Unsubscribe page
  {
    path: 'unsubscribe',
    component: SubscriptionActionComponent,
    data: { action: 'unsubscribe' }
  },

  // Redirect unknown URLs to the dashboard
  {
    path: '**',
    redirectTo: ''
  }
];
