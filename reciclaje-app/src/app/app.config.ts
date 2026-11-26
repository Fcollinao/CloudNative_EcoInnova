import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideZoneChangeDetection
} from '@angular/core';
import {
  HTTP_INTERCEPTORS,
  provideHttpClient,
  withInterceptorsFromDi
} from '@angular/common/http';
import { provideRouter } from '@angular/router';
import {
  InteractionType,
  PublicClientApplication
} from '@azure/msal-browser';
import type { IPublicClientApplication } from '@azure/msal-browser';
import {
  MSAL_INSTANCE,
  MSAL_INTERCEPTOR_CONFIG,
  MsalGuard,
  MsalInterceptor,
  MsalService
} from '@azure/msal-angular';
import type { MsalInterceptorConfiguration } from '@azure/msal-angular';

const API_BASE_URL = 'http://localhost:5000';

export const ECO_INNOVA_SCOPE =
  'api://a831ba97-cfff-494a-87a6-23a119b6a6c6/access_as_user';

export function MSALInstanceFactory(): IPublicClientApplication {
  return new PublicClientApplication({
    auth: {
      clientId: 'ec1ea4fc-cecf-4ca6-9bf0-b89f7379a2b1',
      authority:
        'https://login.microsoftonline.com/1d07937f-fb61-42b5-b010-f7e44723ec84',
      redirectUri: 'http://localhost:4200/auth/redirect'
    },
    cache: {
      cacheLocation: 'localStorage'
    }
  });
}

export function MSALInterceptorConfigFactory(): MsalInterceptorConfiguration {
  return {
    interactionType: InteractionType.Popup,
    protectedResourceMap: new Map<string, string[]>([
      [`${API_BASE_URL}/api/puntos`, [ECO_INNOVA_SCOPE]]
    ])
  };
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter([]),
    provideHttpClient(withInterceptorsFromDi()),
    {
      provide: MSAL_INSTANCE,
      useFactory: MSALInstanceFactory
    },
    provideAppInitializer(() => inject(MSAL_INSTANCE).initialize()),
    {
      provide: MSAL_INTERCEPTOR_CONFIG,
      useFactory: MSALInterceptorConfigFactory
    },
    {
      provide: HTTP_INTERCEPTORS,
      useClass: MsalInterceptor,
      multi: true
    },
    MsalService,
    MsalGuard
  ]
};
