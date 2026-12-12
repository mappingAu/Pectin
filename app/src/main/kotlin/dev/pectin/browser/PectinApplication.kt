package dev.pectin.browser

import android.app.Application

/**
 * Process-wide entry point. Dependency injection is manual (see `docs/ARCHITECTURE.md`);
 * this class will own the application graph once the browser engine lands.
 */
class PectinApplication : Application()
