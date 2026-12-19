// Applies the saved theme before the page paints, so it never flashes the wrong colours.
// It's a separate file (not inline in index.html) so the site's Content Security Policy can block inline scripts.
try {
  var t = localStorage.getItem('liftr.theme');
  if (t === 'dark' || (!t && window.matchMedia('(prefers-color-scheme: dark)').matches)) document.documentElement.classList.add('dark');
} catch (e) {}
