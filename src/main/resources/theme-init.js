(() => {
  const storageKey = 'cinelog-theme';
  const root = document.documentElement;
  const systemPreference = window.matchMedia('(prefers-color-scheme: dark)');

  const savedTheme = () => {
    try {
      const value = window.localStorage.getItem(storageKey);
      return value === 'light' || value === 'dark' ? value : null;
    } catch (error) {
      return null;
    }
  };

  const syncToggle = (button) => {
    const dark = root.getAttribute('theme') === 'dark';
    const icon = button.querySelector('vaadin-icon');
    if (icon) {
      icon.setAttribute('icon', dark ? 'vaadin:sun' : 'vaadin:moon');
    }
    button.setAttribute('aria-label', dark ? 'Switch to light theme' : 'Switch to dark theme');
    button.setAttribute('title', dark ? 'Switch to light theme' : 'Switch to dark theme');
  };

  const applyTheme = (theme, persist = false) => {
    root.setAttribute('theme', theme);
    root.style.colorScheme = theme;
    if (persist) {
      try {
        window.localStorage.setItem(storageKey, theme);
      } catch (error) {
        // The selected theme still works when storage is unavailable.
      }
    }
    document.querySelectorAll('[data-theme-toggle]').forEach(syncToggle);
  };

  const toggleTheme = () => {
    const theme = root.getAttribute('theme') === 'dark' ? 'light' : 'dark';
    applyTheme(theme, true);
  };

  applyTheme(savedTheme() || (systemPreference.matches ? 'dark' : 'light'));
  systemPreference.addEventListener('change', (event) => {
    if (!savedTheme()) {
      applyTheme(event.matches ? 'dark' : 'light');
    }
  });

  window.cineLogTheme = { sync: syncToggle, toggle: toggleTheme };
})();
