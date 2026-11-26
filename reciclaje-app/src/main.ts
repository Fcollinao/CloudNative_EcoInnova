import 'zone.js';

async function iniciar(): Promise<void> {
  if (window.location.pathname === '/auth/redirect') {
    const { broadcastResponseToMainFrame } =
      await import('@azure/msal-browser/redirect-bridge');

    await broadcastResponseToMainFrame();
    return;
  }

  const { bootstrapApplication } = await import('@angular/platform-browser');
  const { appConfig } = await import('./app/app.config');
  const { AppComponent } = await import('./app/app');

  await bootstrapApplication(AppComponent, appConfig);
}

iniciar().catch((error) => console.error(error));