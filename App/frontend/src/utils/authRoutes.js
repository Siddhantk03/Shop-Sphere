export function getReturnTo(search, origin) {
  const requestedPath = new URLSearchParams(search).get("returnTo");
  if (!requestedPath) return "/";

  try {
    const destination = new URL(requestedPath, origin);
    if (
      destination.origin !== origin
      || destination.pathname === "/login"
      || destination.pathname === "/register"
    ) {
      return "/";
    }
    return `${destination.pathname}${destination.search}${destination.hash}`;
  } catch {
    return "/";
  }
}

export function getAuthPageUrl(mode, returnTo) {
  const query = new URLSearchParams({ returnTo });
  return `/${mode}?${query.toString()}`;
}
