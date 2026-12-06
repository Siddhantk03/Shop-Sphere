export class ApiError extends Error {
  constructor(message, status, code = "") {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.code = code;
  }
}

async function responseError(response) {
  const body = await response.text();
  if (body) {
    try {
      const problem = JSON.parse(body);
      if (problem && typeof problem === "object") {
        const validationMessages = problem.errors && typeof problem.errors === "object"
          ? Object.entries(problem.errors)
            .map(([field, message]) => `${field}: ${message}`)
            .join("; ")
          : "";
        return new ApiError(
          validationMessages
            ? `${problem.detail || "Please correct the following fields"}: ${validationMessages}`
            : problem.detail || problem.message || "The request could not be completed.",
          response.status,
          problem.code || "",
        );
      }
    } catch (error) {
      if (!(error instanceof SyntaxError)) throw error;
      return new ApiError(body.slice(0, 240), response.status);
    }
  }

  if (response.status === 401) {
    return new ApiError("Your sign-in is required or has expired.", response.status);
  }
  if (response.status === 403) {
    return new ApiError("This request is not permitted.", response.status);
  }
  return new ApiError(`The API returned an error (${response.status}).`, response.status);
}

export async function requestJson(path, { method = "GET", body, csrfToken } = {}) {
  const headers = { Accept: "application/json" };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (csrfToken) headers["X-CSRF-TOKEN"] = csrfToken;

  let response;
  try {
    response = await fetch(path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      credentials: "include",
    });
  } catch (error) {
    if (!(error instanceof TypeError)) throw error;
    throw new ApiError("Cannot reach the catalog API. Make sure the Spring Boot backend is running.", 0);
  }

  if (!response.ok) throw await responseError(response);
  if (response.status === 204) return null;

  try {
    return await response.json();
  } catch (error) {
    if (!(error instanceof SyntaxError)) throw error;
    throw new ApiError("The API returned an unexpected response.", response.status);
  }
}
