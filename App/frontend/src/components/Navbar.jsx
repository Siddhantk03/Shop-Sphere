import { useState } from "react";
import { getAuthPageUrl } from "../utils/authRoutes.js";

export default function Navbar({
  categories,
  selectedCategoryId,
  onSelectCategory,
  query,
  onQueryChange,
  user,
  loading,
  onRefresh,
  onSignOut,
  cartCount,
  onOpenCart,
  orderCount = 0,
  onOpenOrders,
}) {
  const [menuOpen, setMenuOpen] = useState(false);
  const returnTo = `${window.location.pathname}${window.location.search}${window.location.hash}`;

  function selectCategory(categoryId) {
    onSelectCategory(categoryId);
    setMenuOpen(false);
  }

  return (
    <header className="site-header">
      <div className="announcement-bar">
        <span>NEW SEASON, NEW FAVORITES</span>
        <a href="#products">Discover the latest collection</a>
      </div>
      <div className="topbar">
        <button
          className="menu-button"
          type="button"
          aria-expanded={menuOpen}
          aria-controls="category-navigation"
          onClick={() => setMenuOpen((open) => !open)}
        >
          <svg aria-hidden="true" viewBox="0 0 20 20">
            <path d="M3 5h14M3 10h14M3 15h14" />
          </svg>
          <span>All</span>
        </button>

        <a className="brand" href="/" aria-label="ShopSphere home">
          <span className="brand__mark" aria-hidden="true">S</span>
          <span>shopsphere</span>
        </a>

        <label className="header-search">
          <span className="visually-hidden">Search products</span>
          <input
            type="search"
            placeholder="Search products"
            value={query}
            onChange={(event) => onQueryChange(event.target.value)}
          />
          <span aria-hidden="true" className="header-search__icon">
            <svg viewBox="0 0 20 20">
              <circle cx="8.5" cy="8.5" r="5.5" />
              <path d="m13 13 4 4" />
            </svg>
          </span>
        </label>

        <div className="topbar__actions">
          {user ? (
            <>
              {user.role === "ADMIN" && <a className="header-action" href="/admin">Admin</a>}
              <span className="account-label" title={user.email}>Hi, {user.email}</span>
              <button
                className="header-action"
                type="button"
                onClick={onRefresh}
                disabled={loading}
              >
                {loading ? "Loading" : "Refresh"}
              </button>
              <button className="header-action" type="button" onClick={onSignOut}>
                Sign out
              </button>
            </>
          ) : (
            <>
              <a className="header-action" href={getAuthPageUrl("login", returnTo)}>Log in</a>
              <a className="header-action" href={getAuthPageUrl("register", returnTo)}>Register</a>
            </>
          )}
          <button
            className="cart-button orders-button"
            type="button"
            onClick={onOpenOrders}
            aria-label={user ? "View your orders" : "Sign in to view your orders"}
          >
            <svg aria-hidden="true" viewBox="0 0 24 24">
              <path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z" />
              <path d="m3.3 7 8.7 5 8.7-5" />
              <path d="M12 22V12" />
            </svg>
            <span>Orders</span>
            {user && orderCount > 0 && (
              <span className="cart-button__count" aria-hidden="true">{orderCount}</span>
            )}
          </button>
          <button
            className="cart-button"
            type="button"
            onClick={onOpenCart}
            aria-label={user
              ? `Open cart, ${cartCount} ${cartCount === 1 ? "item" : "items"}`
              : "Sign in to view your cart"}
          >
            <svg aria-hidden="true" viewBox="0 0 24 24">
              <path d="M3 4h2l2.2 11.1a2 2 0 0 0 2 1.6h8.5a2 2 0 0 0 1.9-1.4L22 8H6" />
              <circle cx="10" cy="20" r="1.3" />
              <circle cx="18" cy="20" r="1.3" />
            </svg>
            <span>Cart</span>
            {user && <span className="cart-button__count" aria-hidden="true">{cartCount}</span>}
          </button>
        </div>
      </div>

      <nav
        id="category-navigation"
        className={`category-nav ${menuOpen ? "category-nav--open" : ""}`}
        aria-label="Product categories"
      >
        <button
          className={`category-nav__item ${selectedCategoryId === null ? "category-nav__item--selected" : ""}`}
          type="button"
          aria-pressed={selectedCategoryId === null}
          onClick={() => selectCategory(null)}
        >
          All products
        </button>
        {categories.map((category) => (
          <button
            className={`category-nav__item ${String(selectedCategoryId) === String(category.id) ? "category-nav__item--selected" : ""}`}
            key={category.id}
            type="button"
            aria-pressed={String(selectedCategoryId) === String(category.id)}
            onClick={() => selectCategory(category.id)}
          >
            {category.name}
          </button>
        ))}
      </nav>
    </header>
  );
}
