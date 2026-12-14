import { useCallback, useEffect, useMemo, useState } from "react";
import { requestJson } from "../services/apiClient.js";
import { getCsrfToken, getCurrentUser } from "../services/authService.js";
import HealthMonitor from "../components/HealthMonitor.jsx";
import { getAuthPageUrl } from "../utils/authRoutes.js";

const TABS = [
  ["dashboard", "Overview"],
  ["health", "System health"],
  ["products", "Products"],
  ["categories", "Categories"],
  ["orders", "Orders"],
  ["customers", "Customers"],
  ["promotions", "Promotions"],
  ["admins", "Admin users"],
  ["audit", "Audit log"],
  ["reviews", "Reviews"],
];

const EMPTY_PRODUCT = {
  name: "",
  description: "",
  price: "",
  stockQuantity: "0",
  imageUrl: "",
  externalUrl: "",
  categoryId: "",
};

const EMPTY_PROMOTION = {
  code: "",
  percentOff: "10",
  minimumOrderPaise: "0",
  maxUses: "",
  eligibleEmail: "",
  validFrom: "",
  validUntil: "",
  active: true,
};

function money(amountPaise) {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format((amountPaise || 0) / 100);
}

function pageQuery(page, query) {
  const params = new URLSearchParams({ page: String(page), size: "15" });
  if (query.trim()) params.set("q", query.trim());
  return params.toString();
}

function nextFulfillment(status) {
  return {
    UNFULFILLED: "PROCESSING",
    PROCESSING: "SHIPPED",
    SHIPPED: "DELIVERED",
  }[status] || "";
}

function localDateTimeValue(value) {
  if (!value) return "";
  const date = new Date(value);
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
  return date.toISOString().slice(0, 16);
}

function formatDate(value) {
  if (!value) return "—";
  return new Date(value).toLocaleString();
}

function ErrorState({ error }) {
  if (!error) return null;
  return <p className="admin-alert admin-alert--error" role="alert">{error}</p>;
}

function PageControls({ result, page, setPage }) {
  if (!result || result.totalPages <= 1) return null;
  return (
    <nav className="admin-pagination" aria-label="Pagination">
      <button type="button" disabled={page <= 0} onClick={() => setPage(page - 1)}>Previous</button>
      <span>Page {page + 1} of {result.totalPages} · {result.totalElements} records</span>
      <button
        type="button"
        disabled={page + 1 >= result.totalPages}
        onClick={() => setPage(page + 1)}
      >
        Next
      </button>
    </nav>
  );
}

export default function AdminPage() {
  const [user, setUser] = useState(null);
  const [csrfToken, setCsrfToken] = useState("");
  const [tab, setTab] = useState("dashboard");
  const [page, setPage] = useState(0);
  const [queryInput, setQueryInput] = useState("");
  const [query, setQuery] = useState("");
  const [result, setResult] = useState(null);
  const [dashboard, setDashboard] = useState(null);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [refreshKey, setRefreshKey] = useState(0);
  const [productForm, setProductForm] = useState(EMPTY_PRODUCT);
  const [editingProductId, setEditingProductId] = useState(null);
  const [categoryForm, setCategoryForm] = useState({ name: "", description: "" });
  const [editingCategoryId, setEditingCategoryId] = useState(null);
  const [customerOrders, setCustomerOrders] = useState(null);
  const [paymentDetails, setPaymentDetails] = useState({});
  const [roleForm, setRoleForm] = useState({ userId: "", role: "ADMIN" });
  const [promotionForm, setPromotionForm] = useState(EMPTY_PROMOTION);
  const [editingPromotionId, setEditingPromotionId] = useState(null);
  const [dateRange, setDateRange] = useState(() => {
    const to = new Date();
    const from = new Date(to);
    from.setDate(from.getDate() - 29);
    return { from: from.toISOString().slice(0, 10), to: to.toISOString().slice(0, 10) };
  });

  const reload = useCallback(() => setRefreshKey((value) => value + 1), []);

  useEffect(() => {
    let active = true;
    async function initialize() {
      setLoading(true);
      setError("");
      try {
        const [csrf, currentUser] = await Promise.all([getCsrfToken(), getCurrentUser()]);
        if (!active) return;
        setCsrfToken(csrf.token);
        setUser(currentUser);
      } catch (requestError) {
        if (active) setError(requestError.message);
      } finally {
        if (active) setLoading(false);
      }
    }
    initialize();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!user || user.role !== "ADMIN") return undefined;
    let active = true;
    async function loadTab() {
      setLoading(true);
      setError("");
      setNotice("");
      try {
        let next;
        if (tab === "dashboard") {
          const params = new URLSearchParams(dateRange);
          next = await requestJson(`/api/admin/dashboard?${params}`);
          if (active) setDashboard(next);
        } else if (tab === "categories") {
          next = await requestJson("/api/admin/categories");
          if (active) setCategories(next);
        } else if (["products", "orders", "customers", "promotions", "admins", "audit"].includes(tab)) {
          const queryString = pageQuery(page, query);
          const includeArchived = tab === "products" ? "&includeArchived=true" : "";
          next = await requestJson(`/api/admin/${tab}?${queryString}${includeArchived}`);
          if (active) setResult(next);
          if (tab === "products") {
            const categoryList = await requestJson("/api/admin/categories");
            if (active) setCategories(categoryList);
          }
        }
      } catch (requestError) {
        if (active) setError(requestError.message);
      } finally {
        if (active) setLoading(false);
      }
    }
    loadTab();
    return () => { active = false; };
  }, [user, tab, page, query, refreshKey, dateRange]);

  const isAdmin = user?.role === "ADMIN";
  const rows = result?.items || [];
  const selectedTabTitle = useMemo(
    () => TABS.find(([id]) => id === tab)?.[1] || "Admin",
    [tab],
  );

  async function mutate(path, method, body) {
    setError("");
    setNotice("");
    try {
      const response = await requestJson(path, { method, body, csrfToken });
      setNotice("Changes saved.");
      reload();
      return response;
    } catch (requestError) {
      setError(requestError.message);
      return null;
    }
  }

  function selectTab(nextTab) {
    setTab(nextTab);
    setPage(0);
    setQuery("");
    setQueryInput("");
    setResult(null);
    setNotice("");
    setError("");
  }

  function submitSearch(event) {
    event.preventDefault();
    setPage(0);
    setQuery(queryInput);
  }

  async function submitProduct(event) {
    event.preventDefault();
    const payload = {
      ...productForm,
      price: Number(productForm.price),
      stockQuantity: Number(productForm.stockQuantity),
      categoryId: productForm.categoryId ? Number(productForm.categoryId) : null,
      externalUrl: productForm.externalUrl.trim() || null,
    };
    const saved = await mutate(
      editingProductId ? `/api/admin/products/${editingProductId}` : "/api/admin/products",
      editingProductId ? "PUT" : "POST",
      payload,
    );
    if (saved) {
      setProductForm(EMPTY_PRODUCT);
      setEditingProductId(null);
    }
  }

  function editProduct(product) {
    setEditingProductId(product.id);
    setProductForm({
      name: product.name,
      description: product.description || "",
      price: String(product.price),
      stockQuantity: String(product.stockQuantity),
      imageUrl: product.imageUrl || "",
      externalUrl: product.externalUrl || "",
      categoryId: product.categoryId ? String(product.categoryId) : "",
    });
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  async function adjustStock(event, productId) {
    event.preventDefault();
    const form = event.currentTarget;
    const formData = new FormData(form);
    const adjustment = Number(formData.get("adjustment"));
    const reason = String(formData.get("reason") || "").trim();
    const saved = await mutate(`/api/admin/products/${productId}/stock-adjustments`, "POST", {
      adjustment,
      reason,
    });
    if (saved) form.reset();
  }

  async function submitCategory(event) {
    event.preventDefault();
    const saved = await mutate(
      editingCategoryId ? `/api/admin/categories/${editingCategoryId}` : "/api/admin/categories",
      editingCategoryId ? "PUT" : "POST",
      categoryForm,
    );
    if (saved) {
      setCategoryForm({ name: "", description: "" });
      setEditingCategoryId(null);
    }
  }

  async function updateFulfillment(order, nextStatus) {
    const updated = await mutate(`/api/admin/orders/${order.id}/fulfillment`, "PATCH", { status: nextStatus });
    if (updated && customerOrders) {
      setCustomerOrders((current) => ({
        ...current,
        items: current.items.map((entry) => entry.id === order.id ? updated : entry),
      }));
    }
  }

  async function requestRefund(event, order) {
    event.preventDefault();
    const amountInput = new FormData(event.currentTarget).get("amount");
    const amountPaise = Math.round(Number(amountInput) * 100);
    if (!Number.isSafeInteger(amountPaise) || amountPaise <= 0) {
      setError("Enter a valid refund amount greater than zero.");
      return;
    }
    const response = await mutate(`/api/admin/orders/${order.id}/refunds`, "POST", {
      amountPaise,
      idempotencyKey: window.crypto.randomUUID(),
    });
    if (response) {
      setNotice(`Refund ${response.status.toLowerCase()} (reference ${response.providerRefundId || "pending"}).`);
      reload();
    }
  }

  async function loadPaymentDetails(orderId) {
    if (paymentDetails[orderId]) return;
    try {
      const details = await requestJson(`/api/admin/orders/${orderId}/payment`);
      setPaymentDetails((current) => ({ ...current, [orderId]: details }));
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function refreshRefund(refundId, orderId) {
    const updated = await mutate(`/api/admin/refunds/${refundId}/refresh`, "POST");
    if (updated) {
      setPaymentDetails((current) => {
        const existing = current[orderId];
        if (!existing) return current;
        return {
          ...current,
          [orderId]: {
            ...existing,
            refunds: existing.refunds.map((refund) => refund.id === updated.id
              ? { ...refund, status: updated.status, providerRefundId: updated.providerRefundId, updatedAt: updated.updatedAt }
              : refund),
          },
        };
      });
    }
  }

  async function showCustomerOrders(customer) {
    setError("");
    setCustomerOrders(null);
    try {
      const history = await requestJson(`/api/admin/customers/${customer.id}/orders?page=0&size=15`);
      setCustomerOrders({ customer, ...history });
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function changeRole(userId, role) {
    if (!userId) {
      setError("Enter a customer ID before changing access.");
      return;
    }
    if (role === "ADMIN" && !window.confirm("Grant this account administrator access?")) return;
    const updated = await mutate(`/api/admin/users/${userId}/role`, "PUT", { role });
    if (updated) setRoleForm({ userId: "", role: "ADMIN" });
  }

  function editPromotion(promotion) {
    setEditingPromotionId(promotion.id);
    setPromotionForm({
      code: promotion.code,
      percentOff: String(promotion.percentOff),
      minimumOrderPaise: String(promotion.minimumOrderPaise),
      maxUses: promotion.maxUses == null ? "" : String(promotion.maxUses),
      eligibleEmail: promotion.eligibleEmail || "",
      validFrom: localDateTimeValue(promotion.validFrom),
      validUntil: localDateTimeValue(promotion.validUntil),
      active: promotion.active,
    });
  }

  async function submitPromotion(event) {
    event.preventDefault();
    const payload = {
      ...promotionForm,
      percentOff: Number(promotionForm.percentOff),
      minimumOrderPaise: Number(promotionForm.minimumOrderPaise),
      maxUses: promotionForm.maxUses ? Number(promotionForm.maxUses) : null,
      eligibleEmail: promotionForm.eligibleEmail || null,
      validFrom: new Date(promotionForm.validFrom).toISOString(),
      validUntil: new Date(promotionForm.validUntil).toISOString(),
    };
    const saved = await mutate(
      editingPromotionId ? `/api/admin/promotions/${editingPromotionId}` : "/api/admin/promotions",
      editingPromotionId ? "PUT" : "POST",
      payload,
    );
    if (saved) {
      setPromotionForm(EMPTY_PROMOTION);
      setEditingPromotionId(null);
    }
  }

  if (loading && !user && !error) {
    return <main className="admin-gate" role="status">Checking administrator access…</main>;
  }
  if (!isAdmin) {
    const loginUrl = getAuthPageUrl("login", "/admin");
    const forbidden = user && user.role !== "ADMIN";
    return (
      <main className="admin-gate">
        <a className="admin-brand" href="/">ShopSphere</a>
        <section className="admin-gate__card">
          <span className="admin-kicker">SECURE ADMINISTRATION</span>
          <h1>{forbidden ? "Administrator access required" : "Sign in to continue"}</h1>
          <p>
            {forbidden
              ? "This account does not have administrator access. Customer accounts cannot access admin tools."
              : error || "Sign in with an administrator account to manage the store."}
          </p>
          <ErrorState error={error && !forbidden ? error : ""} />
          {forbidden
            ? <a className="admin-button" href="/">Return to the store</a>
            : <a className="admin-button" href={loginUrl}>Sign in</a>}
        </section>
      </main>
    );
  }

  return (
    <main className="admin-shell">
      <aside className="admin-sidebar">
        <a className="admin-brand" href="/" aria-label="ShopSphere store">ShopSphere</a>
        <p className="admin-sidebar__label">STORE MANAGEMENT</p>
        <nav className="admin-menu" aria-label="Admin sections">
          {TABS.map(([id, label]) => (
            <button
              key={id}
              type="button"
              className={tab === id ? "is-active" : ""}
              aria-current={tab === id ? "page" : undefined}
              onClick={() => selectTab(id)}
            >
              <span aria-hidden="true">{({
                dashboard: "◫", products: "▦", categories: "▤", orders: "▣",
                customers: "◉", promotions: "%", admins: "♙", audit: "◷", reviews: "☆",
              })[id]}</span>
              {label}
            </button>
          ))}
        </nav>
        <div className="admin-sidebar__footer">
          <span>{user.email}</span>
          <a href="/">View storefront</a>
        </div>
      </aside>

      <section className="admin-main">
        <header className="admin-topbar">
          <div>
            <span className="admin-kicker">SHOPSPHERE / ADMIN</span>
            <h1>{selectedTabTitle}</h1>
          </div>
          <div className="admin-topbar__actions">
            <span className="admin-user-pill">{user.email}</span>
            <button type="button" onClick={reload} disabled={loading}>Refresh</button>
          </div>
        </header>

        <div className="admin-content">
          <ErrorState error={error} />
          {notice && <p className="admin-alert admin-alert--success" role="status">{notice}</p>}
          {loading && <p className="admin-loading" role="status">Loading store data…</p>}

          {tab === "dashboard" && (
            <Dashboard
              dashboard={dashboard}
              dateRange={dateRange}
              onDateRangeChange={setDateRange}
            />
          )}

          {tab === "health" && <HealthMonitor refreshKey={refreshKey} />}

          {tab === "products" && (
            <section className="admin-panel">
              <h2>{editingProductId ? "Edit product" : "Add product"}</h2>
              <form className="admin-form admin-form--grid" onSubmit={submitProduct}>
                <label>Name<input required maxLength={150} value={productForm.name} onChange={(event) => setProductForm({ ...productForm, name: event.target.value })} /></label>
                <label>Price (INR)<input required type="number" min="0.01" step="0.01" value={productForm.price} onChange={(event) => setProductForm({ ...productForm, price: event.target.value })} /></label>
                <label>Stock<input required type="number" min="0" step="1" value={productForm.stockQuantity} onChange={(event) => setProductForm({ ...productForm, stockQuantity: event.target.value })} /></label>
                <label>Category
                  <select value={productForm.categoryId} onChange={(event) => setProductForm({ ...productForm, categoryId: event.target.value })}>
                    <option value="">Uncategorized</option>
                    {categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
                  </select>
                </label>
                <label className="admin-form__wide">Image URL<input type="url" maxLength={2048} value={productForm.imageUrl} onChange={(event) => setProductForm({ ...productForm, imageUrl: event.target.value })} /></label>
                <label className="admin-form__wide">External product URL<input type="url" maxLength={2048} value={productForm.externalUrl} onChange={(event) => setProductForm({ ...productForm, externalUrl: event.target.value })} /></label>
                <label className="admin-form__wide">Description<textarea maxLength={2000} rows="2" value={productForm.description} onChange={(event) => setProductForm({ ...productForm, description: event.target.value })} /></label>
                <div className="admin-form__wide admin-form__actions">
                  <button className="admin-button" type="submit">{editingProductId ? "Save product" : "Add product"}</button>
                  {editingProductId && <button className="admin-button admin-button--light" type="button" onClick={() => { setEditingProductId(null); setProductForm(EMPTY_PRODUCT); }}>Cancel</button>}
                </div>
              </form>

              <SearchBar queryInput={queryInput} setQueryInput={setQueryInput} onSubmit={submitSearch} />
              <div className="admin-table-wrap">
                <table className="admin-table">
                  <thead><tr><th>Product</th><th>Price</th><th>Available / total</th><th>Status</th><th>Manage</th></tr></thead>
                  <tbody>
                    {rows.map((product) => (
                      <tr key={product.id}>
                        <td><strong>{product.name}</strong><small>{product.categoryName || "Uncategorized"}</small></td>
                        <td>{money(Math.round(product.price * 100))}</td>
                        <td>{product.availableStockQuantity} / {product.stockQuantity}</td>
                        <td>{product.archived ? "Archived" : "Active"}</td>
                        <td>
                          <div className="admin-row-actions">
                            <button type="button" onClick={() => editProduct(product)}>Edit</button>
                            <button type="button" onClick={() => mutate(`/api/admin/products/${product.id}/archive`, "PATCH", { archived: !product.archived })}>
                              {product.archived ? "Restore" : "Archive"}
                            </button>
                            <button
                              type="button"
                              onClick={() => {
                                if (window.confirm(`Permanently delete ${product.name}? This is blocked when it has orders or reserved stock.`)) {
                                  void mutate(`/api/admin/products/${product.id}`, "DELETE");
                                }
                              }}
                            >
                              Delete
                            </button>
                          </div>
                          <form className="admin-stock-form" onSubmit={(event) => adjustStock(event, product.id)}>
                            <label className="visually-hidden" htmlFor={`stock-delta-${product.id}`}>Stock adjustment for {product.name}</label>
                            <input id={`stock-delta-${product.id}`} name="adjustment" type="number" step="1" required placeholder="+/- units" />
                            <label className="visually-hidden" htmlFor={`stock-reason-${product.id}`}>Reason for stock adjustment</label>
                            <input id={`stock-reason-${product.id}`} name="reason" maxLength="200" required placeholder="Reason" />
                            <button type="submit">Adjust</button>
                          </form>
                        </td>
                      </tr>
                    ))}
                    {!loading && rows.length === 0 && <tr><td colSpan="5">No products match this search.</td></tr>}
                  </tbody>
                </table>
              </div>
              <PageControls result={result} page={page} setPage={setPage} />
            </section>
          )}

          {tab === "categories" && (
            <section className="admin-panel">
              <h2>{editingCategoryId ? "Edit category" : "Create category"}</h2>
              <form className="admin-form admin-form--grid" onSubmit={submitCategory}>
                <label>Name<input required maxLength={100} value={categoryForm.name} onChange={(event) => setCategoryForm({ ...categoryForm, name: event.target.value })} /></label>
                <label>Description<input maxLength={2000} value={categoryForm.description} onChange={(event) => setCategoryForm({ ...categoryForm, description: event.target.value })} /></label>
                <div className="admin-form__actions"><button className="admin-button" type="submit">{editingCategoryId ? "Save" : "Create"}</button></div>
              </form>
              <p className="admin-muted">Categories are displayed alphabetically in the storefront. A category with products cannot be deleted.</p>
              <div className="admin-table-wrap"><table className="admin-table">
                <thead><tr><th>Category</th><th>Description</th><th>Actions</th></tr></thead>
                <tbody>{categories.map((category) => (
                  <tr key={category.id}>
                    <td>{category.name}</td><td>{category.description || "—"}</td>
                    <td className="admin-row-actions">
                      <button type="button" onClick={() => { setEditingCategoryId(category.id); setCategoryForm({ name: category.name, description: category.description || "" }); }}>Edit</button>
                      <button type="button" onClick={() => mutate(`/api/admin/categories/${category.id}`, "DELETE")}>Delete</button>
                    </td>
                  </tr>
                ))}</tbody>
              </table></div>
            </section>
          )}

          {tab === "orders" && (
            <section className="admin-panel">
              <p className="admin-muted">Payment state is provider-verified; fulfillment advances separately and is recorded in the audit history.</p>
              <SearchBar queryInput={queryInput} setQueryInput={setQueryInput} onSubmit={submitSearch} placeholder="Search order ID or customer email" />
              <div className="admin-table-wrap"><table className="admin-table">
                <thead><tr><th>Order</th><th>Customer</th><th>Total</th><th>Payment</th><th>Fulfillment</th><th>Actions</th></tr></thead>
                <tbody>{rows.map((order) => {
                  const next = nextFulfillment(order.fulfillmentStatus);
                  return (
                    <tr key={order.id}>
                      <td><strong>#{order.id}</strong><small>{formatDate(order.createdAt)}</small><details className="admin-order-items"><summary>Items ({order.items.length})</summary>{order.items.map((item, index) => <p key={`${item.productName}-${index}`}>{item.quantity} × {item.productName} · {money(Math.round(item.lineTotal * 100))}</p>)}</details></td>
                      <td>{order.customerEmail}</td>
                      <td>{money(order.amountPaise)}{order.promotionCode && <small>Code {order.promotionCode} · -{money(order.discountPaise)}</small>}</td>
                      <td>{order.paymentStatus}</td>
                      <td>{order.fulfillmentStatus}</td>
                      <td>
                        <details className="admin-payment-details" onToggle={(event) => {
                          if (event.currentTarget.open) void loadPaymentDetails(order.id);
                        }}>
                          <summary>Payment details</summary>
                          {paymentDetails[order.id] ? (
                            <>
                              <p>Provider payment: {paymentDetails[order.id].providerPaymentId}</p>
                              <p>State: {paymentDetails[order.id].status} · Captured {money(paymentDetails[order.id].capturedAmountPaise)}</p>
                              {paymentDetails[order.id].refunds.map((refund) => (
                                <div className="admin-refund-status" key={refund.id}>
                                  <span>{money(refund.amountPaise)} · {refund.status}</span>
                                  {refund.status === "PENDING" && <button type="button" onClick={() => refreshRefund(refund.id, order.id)}>Refresh status</button>}
                                </div>
                              ))}
                            </>
                          ) : <span>Loading provider details…</span>}
                        </details>
                        {next && <button type="button" onClick={() => updateFulfillment(order, next)}>Mark {next.toLowerCase()}</button>}
                        {order.paymentStatus === "PAID" && (
                          <details className="admin-refund">
                            <summary>Refund</summary>
                            <form onSubmit={(event) => requestRefund(event, order)}>
                              <label>Amount (INR)<input name="amount" type="number" min="0.01" step="0.01" max={(order.amountPaise / 100).toFixed(2)} required /></label>
                              <button type="submit">Request provider refund</button>
                            </form>
                            <small>Refund is complete only after Razorpay reports it processed.</small>
                          </details>
                        )}
                      </td>
                    </tr>
                  );
                })}
                {!loading && rows.length === 0 && <tr><td colSpan="6">No orders found.</td></tr>}
                </tbody>
              </table></div>
              <PageControls result={result} page={page} setPage={setPage} />
            </section>
          )}

          {tab === "customers" && (
            <section className="admin-panel">
              <p className="admin-muted">Email and phone are masked. Only order history necessary for support is shown.</p>
              <SearchBar queryInput={queryInput} setQueryInput={setQueryInput} onSubmit={submitSearch} placeholder="Search customers by email" />
              <div className="admin-table-wrap"><table className="admin-table">
                <thead><tr><th>Customer ID</th><th>Email</th><th>Phone</th><th>Orders</th><th>History</th><th>Access</th></tr></thead>
                <tbody>{rows.map((customer) => (
                  <tr key={customer.id}>
                    <td>{customer.id}</td><td>{customer.maskedEmail}</td><td>{customer.maskedPhone}</td><td>{customer.orderCount}</td>
                    <td><button type="button" onClick={() => showCustomerOrders(customer)}>View orders</button></td>
                    <td><button type="button" onClick={() => changeRole(customer.id, "ADMIN")}>Grant admin</button></td>
                  </tr>
                ))}
                {!loading && rows.length === 0 && <tr><td colSpan="6">No customers found.</td></tr>}
                </tbody>
              </table></div>
              {customerOrders && (
                <div className="admin-panel admin-panel--nested">
                  <h3>Order history for {customerOrders.customer.maskedEmail}</h3>
                  {customerOrders.items.map((order) => <p key={order.id}>#{order.id} · {formatDate(order.createdAt)} · {money(order.amountPaise)} · {order.paymentStatus}</p>)}
                  {customerOrders.items.length === 0 && <p>No orders yet.</p>}
                </div>
              )}
              <PageControls result={result} page={page} setPage={setPage} />
            </section>
          )}

          {tab === "promotions" && (
            <section className="admin-panel">
              <h2>{editingPromotionId ? "Edit promotion" : "Create promotion"}</h2>
              <form className="admin-form admin-form--grid" onSubmit={submitPromotion}>
                <label>Code<input required maxLength="32" pattern="[A-Za-z0-9_-]+" value={promotionForm.code} onChange={(event) => setPromotionForm({ ...promotionForm, code: event.target.value.toUpperCase() })} /></label>
                <label>Discount (%)<input required type="number" min="1" max="90" value={promotionForm.percentOff} onChange={(event) => setPromotionForm({ ...promotionForm, percentOff: event.target.value })} /></label>
                <label>Minimum order (paise)<input required type="number" min="0" value={promotionForm.minimumOrderPaise} onChange={(event) => setPromotionForm({ ...promotionForm, minimumOrderPaise: event.target.value })} /></label>
                <label>Maximum uses<input type="number" min="1" value={promotionForm.maxUses} onChange={(event) => setPromotionForm({ ...promotionForm, maxUses: event.target.value })} placeholder="Unlimited" /></label>
                <label>Eligible email (optional)<input type="email" maxLength="254" value={promotionForm.eligibleEmail} onChange={(event) => setPromotionForm({ ...promotionForm, eligibleEmail: event.target.value })} /></label>
                <label>Valid from<input required type="datetime-local" value={promotionForm.validFrom} onChange={(event) => setPromotionForm({ ...promotionForm, validFrom: event.target.value })} /></label>
                <label>Valid until<input required type="datetime-local" value={promotionForm.validUntil} onChange={(event) => setPromotionForm({ ...promotionForm, validUntil: event.target.value })} /></label>
                <label className="admin-checkbox"><input type="checkbox" checked={promotionForm.active} onChange={(event) => setPromotionForm({ ...promotionForm, active: event.target.checked })} /> Active</label>
                <div className="admin-form__actions">
                  <button className="admin-button" type="submit">{editingPromotionId ? "Save promotion" : "Create promotion"}</button>
                  {editingPromotionId && <button className="admin-button admin-button--light" type="button" onClick={() => { setEditingPromotionId(null); setPromotionForm(EMPTY_PROMOTION); }}>Cancel</button>}
                </div>
              </form>
              <p className="admin-muted">Discounts, eligibility, date windows, and usage limits are checked again by the server during checkout.</p>
              <div className="admin-table-wrap"><table className="admin-table">
                <thead><tr><th>Code</th><th>Discount</th><th>Eligibility</th><th>Usage</th><th>Validity</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>{rows.map((promotion) => (
                  <tr key={promotion.id}>
                    <td><strong>{promotion.code}</strong></td><td>{promotion.percentOff}%</td><td>{promotion.eligibleEmail || "All customers"}</td>
                    <td>{promotion.usedCount} used{promotion.maxUses == null ? "" : ` / ${promotion.maxUses}`}{promotion.reservedUses > 0 && <small>{promotion.reservedUses} checkout reservation(s)</small>}</td>
                    <td>{formatDate(promotion.validFrom)}<small>to {formatDate(promotion.validUntil)}</small></td><td>{promotion.active ? "Active" : "Inactive"}</td>
                    <td className="admin-row-actions">
                      <button type="button" onClick={() => editPromotion(promotion)}>Edit</button>
                      <button type="button" onClick={() => mutate(`/api/admin/promotions/${promotion.id}`, "DELETE")}>Delete</button>
                    </td>
                  </tr>
                ))}</tbody>
              </table></div>
              <PageControls result={result} page={page} setPage={setPage} />
            </section>
          )}

          {tab === "admins" && (
            <section className="admin-panel">
              <h2>Manage administrator access</h2>
              <p className="admin-muted">Only existing customer accounts can be promoted. The server prevents removal of the final administrator and records each role change.</p>
              <form className="admin-form admin-role-form" onSubmit={(event) => { event.preventDefault(); void changeRole(roleForm.userId, roleForm.role); }}>
                <label>Customer or admin user ID<input required type="number" min="1" value={roleForm.userId} onChange={(event) => setRoleForm({ ...roleForm, userId: event.target.value })} /></label>
                <label>New role<select value={roleForm.role} onChange={(event) => setRoleForm({ ...roleForm, role: event.target.value })}><option value="ADMIN">Administrator</option><option value="CUSTOMER">Customer</option></select></label>
                <button className="admin-button" type="submit">Update access</button>
              </form>
              <div className="admin-table-wrap"><table className="admin-table">
                <thead><tr><th>ID</th><th>Email</th><th>Role</th></tr></thead>
                <tbody>{rows.map((admin) => <tr key={admin.id}><td>{admin.id}</td><td>{admin.email}</td><td>{admin.role}</td></tr>)}</tbody>
              </table></div>
              <PageControls result={result} page={page} setPage={setPage} />
            </section>
          )}

          {tab === "audit" && (
            <section className="admin-panel">
              <p className="admin-muted">Sensitive changes record the acting administrator, timestamp, entity, and action. Audit entries are append-only in this interface.</p>
              <SearchBar queryInput={queryInput} setQueryInput={setQueryInput} onSubmit={submitSearch} placeholder="Search actions, records, or admin" />
              <div className="admin-table-wrap"><table className="admin-table">
                <thead><tr><th>Time</th><th>Administrator</th><th>Action</th><th>Record</th><th>Details</th></tr></thead>
                <tbody>{rows.map((entry) => (
                  <tr key={entry.id}><td>{formatDate(entry.createdAt)}</td><td>{entry.actorEmail}</td><td>{entry.action}</td><td>{entry.entityType} #{entry.entityId}</td><td>{entry.summary}</td></tr>
                ))}
                {!loading && rows.length === 0 && <tr><td colSpan="5">No audit activity found.</td></tr>}
                </tbody>
              </table></div>
              <PageControls result={result} page={page} setPage={setPage} />
            </section>
          )}

          {tab === "reviews" && (
            <section className="admin-panel admin-unavailable">
              <h2>Reviews are not enabled</h2>
              <p>This project does not currently have a review or report data model. No review moderation controls are exposed until customer review storage and reporting are implemented.</p>
            </section>
          )}
        </div>
      </section>
    </main>
  );
}

function SearchBar({ queryInput, setQueryInput, onSubmit, placeholder = "Search" }) {
  return (
    <form className="admin-search" onSubmit={onSubmit}>
      <label className="visually-hidden" htmlFor="admin-search-input">{placeholder}</label>
      <input id="admin-search-input" type="search" value={queryInput} onChange={(event) => setQueryInput(event.target.value)} placeholder={placeholder} />
      <button type="submit">Search</button>
    </form>
  );
}

function Dashboard({ dashboard, dateRange, onDateRangeChange }) {
  if (!dashboard) return null;
  return (
    <div className="admin-dashboard">
      <section className="admin-panel admin-date-filter">
        <div><h2>Store performance</h2><p>{dashboard.revenueDefinition}</p></div>
        <label>From<input type="date" value={dateRange.from} onChange={(event) => onDateRangeChange({ ...dateRange, from: event.target.value })} /></label>
        <label>To<input type="date" value={dateRange.to} onChange={(event) => onDateRangeChange({ ...dateRange, to: event.target.value })} /></label>
      </section>
      <div className="admin-metrics">
        <Metric label="Verified revenue" value={money(dashboard.revenuePaise)} note="Paid orders, before refunds" />
        <Metric label="Orders" value={dashboard.orderCount} note={`${dashboard.paidOrderCount} paid and verified`} />
        <Metric label="Customers" value={dashboard.customerCount} note="All registered customer accounts" />
        <Metric label="Active products" value={dashboard.productCount} note="Excludes archived products" />
      </div>
      <div className="admin-dashboard__columns">
        <section className="admin-panel">
          <h2>Low stock</h2>
          <p className="admin-muted">Threshold: {dashboard.lowStockItems[0]?.threshold ?? 5} available units or fewer.</p>
          {dashboard.lowStockItems.length
            ? dashboard.lowStockItems.map((item) => <div className="admin-list-row" key={item.productId}><span>{item.name}</span><strong>{item.availableStock} left</strong></div>)
            : <p>No low-stock products.</p>}
        </section>
        <section className="admin-panel">
          <h2>Recent admin activity</h2>
          {dashboard.recentActivity.length
            ? dashboard.recentActivity.map((item, index) => <div className="admin-list-row" key={`${item.createdAt}-${index}`}><span><strong>{item.action}</strong><small>{item.summary} · {item.actorEmail}</small></span><time>{formatDate(item.createdAt)}</time></div>)
            : <p>No recorded activity yet.</p>}
        </section>
      </div>
    </div>
  );
}

function Metric({ label, value, note }) {
  return <article className="admin-metric"><span>{label}</span><strong>{value}</strong><small>{note}</small></article>;
}
