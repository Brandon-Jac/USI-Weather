import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  // Email tokens are handled in the browser
  {
    path: 'verify',
    renderMode: RenderMode.Client
  },

  {
    path: 'unsubscribe',
    renderMode: RenderMode.Client
  },

  // Other pages can be prerendered
  {
    path: '**',
    renderMode: RenderMode.Prerender
  }
];
