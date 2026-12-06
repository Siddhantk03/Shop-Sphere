import { Suspense, lazy } from "react";

const AuthPage = lazy(() => import("./pages/AuthPage.jsx"));
const ProductsPage = lazy(() => import("./pages/ProductsPage.jsx"));
const AdminPage = lazy(() => import("./pages/AdminPage.jsx"));

export default function App() {
  const route = window.location.pathname.replace(/\/+$/, "") || "/";
  let page = <ProductsPage />;
  if (route === "/admin" || route.startsWith("/admin/")) {
    page = <AdminPage />;
  } else if (["/login", "/register", "/forgot-password", "/reset-password"].includes(route)) {
    page = <AuthPage mode={route.slice(1)} />;
  }

  return (
    <Suspense
      fallback={
        <div className="catalog-state" role="status">
          <span className="spinner" />
          <p>Loading…</p>
        </div>
      }
    >
      {page}
    </Suspense>
  );
}
