import { Suspense, lazy, useEffect, useMemo, useRef, useState } from "react";
import CategoryShowcase from "../components/CategoryShowcase.jsx";
import Navbar from "../components/Navbar.jsx";
import ProductCard from "../components/ProductCard.jsx";
import PromoRow from "../components/PromoRow.jsx";
import RecommendedDeals from "../components/RecommendedDeals.jsx";

const AuthChoiceDialog = lazy(() => import("../components/AuthChoiceDialog.jsx"));
const CartDrawer = lazy(() => import("../components/CartDrawer.jsx"));
const ChatbotWidget = lazy(() => import("../components/ChatbotWidget.jsx"));
const CheckoutModal = lazy(() => import("../components/CheckoutModal.jsx"));
const OrdersDrawer = lazy(() => import("../components/OrdersDrawer.jsx"));
const ProductDetailDialog = lazy(() => import("../components/ProductDetailDialog.jsx"));

const INITIAL_VISIBLE_PRODUCTS = 24;
const PRODUCTS_PAGE_INCREMENT = 24;
import { promotions } from "../data/promotions.js";
import { getCategories, getProducts } from "../services/productService.js";
import {
  getCsrfToken,
  getCurrentUser,
  logoutAccount,
} from "../services/authService.js";
import {
  addCartItem,
  getCart,
  removeCartItem,
  updateCartItem,
} from "../services/cartService.js";
import { getMyOrders } from "../services/orderService.js";
import {
  checkoutOrder,
  closePaymentOrder,
  createPaymentOrder,
  verifyPayment,
} from "../services/paymentService.js";
import { loadRazorpayCheckout } from "../services/razorpayCheckout.js";
import { getAuthPageUrl } from "../utils/authRoutes.js";
import { filterFashionCatalog } from "../utils/fashionCatalog.js";

const EMPTY_CART = { items: [], itemCount: 0, subtotal: 0, checkoutPending: false };
const EMPTY_ORDERS_PAGE = { items: [], page: 0, size: 20, totalElements: 0, totalPages: 0 };

function isAuthenticationError(error) {
  return error.code === "AUTHENTICATION_REQUIRED" || error.code === "SESSION_EXPIRED";
}

function currentStorePath() {
  return `${window.location.pathname}${window.location.search}${window.location.hash}`;
}

export default function ProductsPage() {
  const [user, setUser] = useState(null);
  const [csrfToken, setCsrfToken] = useState("");
  const [products, setProducts] = useState([]);
  const [allProducts, setAllProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [cart, setCart] = useState(EMPTY_CART);
  const [selectedCategoryId, setSelectedCategoryId] = useState(null);
  const [activeCollection, setActiveCollection] = useState(null);
  const [query, setQuery] = useState("");
  const [loading, setLoading] = useState(true);
  const [cartLoading, setCartLoading] = useState(false);
  const [checkoutLoading, setCheckoutLoading] = useState(false);
  const [error, setError] = useState("");
  const [cartError, setCartError] = useState("");
  const [cartNotice, setCartNotice] = useState("");
  const [promotionCode, setPromotionCode] = useState("");
  const [sessionNotice, setSessionNotice] = useState("");
  const [cartOpen, setCartOpen] = useState(false);
  const [checkoutOpen, setCheckoutOpen] = useState(false);
  const [ordersOpen, setOrdersOpen] = useState(false);
  const [ordersPage, setOrdersPage] = useState(EMPTY_ORDERS_PAGE);
  const [ordersLoading, setOrdersLoading] = useState(false);
  const [ordersError, setOrdersError] = useState("");
  const [authChoiceOpen, setAuthChoiceOpen] = useState(false);
  const [authReturnTo, setAuthReturnTo] = useState("/");
  const [authPromptProduct, setAuthPromptProduct] = useState("");
  const [authPurpose, setAuthPurpose] = useState("cart");
  const [activeProductId, setActiveProductId] = useState(null);
  const [visibleCount, setVisibleCount] = useState(INITIAL_VISIBLE_PRODUCTS);
  const loadMoreSentinelRef = useRef(null);

  const selectedCategory = useMemo(
    () => categories.find((category) => String(category.id) === String(selectedCategoryId)) || null,
    [categories, selectedCategoryId],
  );

  const filteredProducts = useMemo(() => {
    const normalizedQuery = query.trim().toLowerCase();
    const sourceProducts = activeCollection
      ? allProducts.filter(
          (product) =>
            String(product.categoryName || "").trim().toLowerCase()
            === activeCollection.categoryName.toLowerCase(),
        )
      : products;
    return sourceProducts.filter((product) =>
      (activeCollection !== null
        || selectedCategoryId === null
        || String(product.categoryId) === String(selectedCategoryId))
      && (!normalizedQuery
        || `${product.name} ${product.description || ""} ${product.categoryName || ""}`
          .toLowerCase()
          .includes(normalizedQuery)),
    );
  }, [activeCollection, allProducts, products, query, selectedCategoryId]);

  const visibleProducts = useMemo(
    () => filteredProducts.slice(0, visibleCount),
    [filteredProducts, visibleCount],
  );

  const hasMoreProducts = visibleCount < filteredProducts.length;

  useEffect(() => {
    setVisibleCount(INITIAL_VISIBLE_PRODUCTS);
  }, [activeCollection, selectedCategoryId, query]);

  useEffect(() => {
    if (loading || !hasMoreProducts || typeof IntersectionObserver === "undefined") {
      return undefined;
    }
    const sentinel = loadMoreSentinelRef.current;
    if (!sentinel) return undefined;

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          setVisibleCount((current) =>
            Math.min(current + PRODUCTS_PAGE_INCREMENT, filteredProducts.length),
          );
        }
      },
      { rootMargin: "320px 0px" },
    );

    observer.observe(sentinel);
    return () => observer.disconnect();
  }, [loading, hasMoreProducts, filteredProducts.length]);

  useEffect(() => {
    let active = true;

    async function initializeStore() {
      setLoading(true);
      setError("");
      try {
        const [catalogProducts, catalogCategories] = await Promise.all([
          getProducts(),
          getCategories(),
        ]);
        const fashionCatalog = filterFashionCatalog(catalogProducts, catalogCategories);
        let currentUser = null;
        let expiredMessage = "";
        try {
          currentUser = await getCurrentUser();
        } catch (requestError) {
          if (!isAuthenticationError(requestError)) throw requestError;
          if (requestError.code === "SESSION_EXPIRED") expiredMessage = requestError.message;
        }

        const csrf = await getCsrfToken();
        let currentCart = EMPTY_CART;
        let currentOrders = EMPTY_ORDERS_PAGE;
        if (currentUser) {
          try {
            const [fetchedCart, fetchedOrders] = await Promise.all([
              getCart(),
              getMyOrders().catch(() => EMPTY_ORDERS_PAGE),
            ]);
            currentCart = fetchedCart;
            currentOrders = fetchedOrders;
          } catch (requestError) {
            if (!isAuthenticationError(requestError)) throw requestError;
            currentUser = null;
            expiredMessage = requestError.message;
          }
        }

        if (!active) return;
        setAllProducts(catalogProducts);
        setProducts(fashionCatalog.products);
        setCategories(fashionCatalog.categories);
        setUser(currentUser);
        setCsrfToken(csrf.token);
        setCart(currentCart);
        setOrdersPage(currentOrders);
        setSessionNotice(expiredMessage);
      } catch (requestError) {
        if (active) setError(requestError.message);
      } finally {
        if (active) setLoading(false);
      }
    }

    initializeStore();
    return () => {
      active = false;
    };
  }, []);

  async function refreshStore() {
    setLoading(true);
    setError("");
    try {
      const [catalogProducts, catalogCategories] = await Promise.all([
        getProducts(),
        getCategories(),
      ]);
      const fashionCatalog = filterFashionCatalog(catalogProducts, catalogCategories);
      setAllProducts(catalogProducts);
      setProducts(fashionCatalog.products);
      setCategories(fashionCatalog.categories);
      if (user) setCart(await getCart());
    } catch (requestError) {
      if (isAuthenticationError(requestError)) {
        setUser(null);
        setCart(EMPTY_CART);
        setSessionNotice(requestError.message);
      } else {
        setError(requestError.message);
      }
    } finally {
      setLoading(false);
    }
  }

  function chooseCategory(categoryId) {
    setActiveCollection(null);
    setSelectedCategoryId(categoryId);
    setQuery("");
    if (categoryId !== null) {
      document.getElementById("products")?.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  }

  function explorePromotion(promotion) {
    if (promotion?.categoryName) {
      setActiveCollection({
        eyebrow: promotion.eyebrow || "CURATED COLLECTION",
        title: promotion.categoryName,
        categoryName: promotion.categoryName,
      });
      setSelectedCategoryId(null);
      setQuery("");
      return;
    }
    setActiveCollection(null);
  }

  function requireAuthentication(productName = "", purpose = "cart") {
    setAuthPromptProduct(productName);
    setAuthPurpose(purpose);
    setAuthReturnTo(currentStorePath());
    setAuthChoiceOpen(true);
  }

  function handleCartAuthenticationError(requestError) {
    if (!isAuthenticationError(requestError)) return false;
    setUser(null);
    setCart(EMPTY_CART);
    setOrdersPage(EMPTY_ORDERS_PAGE);
    setCartOpen(false);
    setOrdersOpen(false);
    setSessionNotice(requestError.message);
    setAuthPromptProduct("");
    setAuthPurpose("cart");
    setAuthReturnTo(currentStorePath());
    setAuthChoiceOpen(true);
    return true;
  }

  async function loadOrders(page = 0) {
    setOrdersLoading(true);
    setOrdersError("");
    try {
      setOrdersPage(await getMyOrders(page));
    } catch (requestError) {
      if (!handleCartAuthenticationError(requestError)) {
        setOrdersError(requestError.message);
      }
    } finally {
      setOrdersLoading(false);
    }
  }

  function openOrders() {
    if (!user) {
      requireAuthentication("", "orders");
      return;
    }
    setCartOpen(false);
    setOrdersOpen(true);
    void loadOrders(0);
  }

  async function addProductToCart(product) {
    if (!user) {
      requireAuthentication(product.name);
      return;
    }

    setCartLoading(true);
    setCartError("");
    setCartNotice("");
    try {
      setCart(await addCartItem(product.id, 1, csrfToken));
      setCartNotice(`${product.name} added to your cart.`);
      setCartOpen(true);
      setActiveProductId(null);
    } catch (requestError) {
      if (!handleCartAuthenticationError(requestError)) setCartError(requestError.message);
    } finally {
      setCartLoading(false);
    }
  }

  async function buyProductNow(product) {
    if (!user) {
      requireAuthentication(product.name);
      return;
    }

    setCartLoading(true);
    setCartError("");
    setCartNotice("");
    try {
      const existing = cart.items.find((item) => String(item.productId) === String(product.id));
      if (!existing) {
        const activeToken = await ensureCsrfToken();
        setCart(await addCartItem(product.id, 1, activeToken));
      }
      setActiveProductId(null);
      setCartOpen(false);
      setCheckoutOpen(true);
    } catch (requestError) {
      if (!handleCartAuthenticationError(requestError)) setCartError(requestError.message);
    } finally {
      setCartLoading(false);
    }
  }

  function openCheckoutFlow() {
    if (!user) {
      requireAuthentication();
      return;
    }
    setCartError("");
    setCartNotice("");
    setCartOpen(false);
    setCheckoutOpen(true);
  }

  async function changeCart(action, item) {
    setCartLoading(true);
    setCartError("");
    setCartNotice("");
    try {
      setCart(await action(item));
    } catch (requestError) {
      if (!handleCartAuthenticationError(requestError)) {
        setCartError(requestError.message);
        if (requestError.status === 409) {
          try {
            setCart(await getCart());
          } catch (refreshError) {
            if (!handleCartAuthenticationError(refreshError)) {
              setCartError(refreshError.message);
            }
          }
        }
      }
    } finally {
      setCartLoading(false);
    }
  }

  async function buyProductNow(product) {
    if (!user) {
      requireAuthentication(product.name);
      return;
    }

    setCartLoading(true);
    setCartError("");
    setCartNotice("");
    try {
      const existing = cart.items.find((item) => String(item.productId) === String(product.id));
      if (!existing) {
        const activeToken = await ensureCsrfToken();
        setCart(await addCartItem(product.id, 1, activeToken));
      }
      setActiveProductId(null);
      setCartOpen(false);
      setCheckoutOpen(true);
    } catch (requestError) {
      if (!handleCartAuthenticationError(requestError)) setCartError(requestError.message);
    } finally {
      setCartLoading(false);
    }
  }

  function openCheckoutFlow() {
    if (!user) {
      requireAuthentication();
      return;
    }
    setCartError("");
    setCartNotice("");
    setCartOpen(false);
    setCheckoutOpen(true);
  }

  async function refreshAfterPayment() {
    try {
      const [catalogProducts, nextCart, catalogCategories, nextOrders] = await Promise.all([
        getProducts(),
        getCart(),
        getCategories(),
        getMyOrders().catch(() => EMPTY_ORDERS_PAGE),
      ]);
      const fashionCatalog = filterFashionCatalog(catalogProducts, catalogCategories);
      setAllProducts(catalogProducts);
      setProducts(fashionCatalog.products);
      setCategories(fashionCatalog.categories);
      setCart(nextCart);
      setOrdersPage(nextOrders);
    } catch (requestError) {
      if (isAuthenticationError(requestError)) {
        setUser(null);
        setCart(EMPTY_CART);
        setOrdersPage(EMPTY_ORDERS_PAGE);
        setSessionNotice(requestError.message);
      } else {
        setCartError(requestError.message);
      }
    }
  }

  async function ensureCsrfToken() {
    if (csrfToken) return csrfToken;
    const csrf = await getCsrfToken();
    setCsrfToken(csrf.token);
    return csrf.token;
  }

  async function closeCheckout(orderId, reason, paymentId, tokenOverride) {
    setCheckoutLoading(true);
    setCartError("");
    try {
      const activeToken = tokenOverride || await ensureCsrfToken();
      const result = await closePaymentOrder(orderId, reason, activeToken, paymentId);
      await refreshAfterPayment();
      setCartNotice(result.message);
    } catch (requestError) {
      setCartError(requestError.message);
    } finally {
      setCheckoutLoading(false);
    }
  }

  async function cancelPendingCheckout() {
    setCheckoutLoading(true);
    setCartError("");
    setCartNotice("");
    try {
      const activeToken = await ensureCsrfToken();
      const pendingOrder = await createPaymentOrder(activeToken, promotionCode);
      const result = await closePaymentOrder(pendingOrder.orderId, "CANCELLED", activeToken);
      await refreshAfterPayment();
      setCartNotice(result.message);
    } catch (requestError) {
      if (!handleCartAuthenticationError(requestError)) {
        setCartError(requestError.message);
      }
    } finally {
      setCheckoutLoading(false);
    }
  }

  async function confirmPayment(paymentResponse, tokenOverride) {
    setCheckoutLoading(true);
    setCartError("");
    try {
      const activeToken = tokenOverride || await ensureCsrfToken();
      const result = await verifyPayment(paymentResponse, activeToken);
      if (!result.verified) {
        throw new Error("The payment has not been verified. Your cart has not been cleared.");
      }
      setCartNotice(result.message);
      setPromotionCode("");
      await refreshAfterPayment();
    } catch (requestError) {
      setCartError(requestError.message);
    } finally {
      setCheckoutLoading(false);
    }
  }

  async function startCheckout(addressId) {
    if (!addressId) {
      setCartError("Please select a delivery address before proceeding to payment.");
      return;
    }
    setCheckoutLoading(true);
    setCartError("");
    setCartNotice("");
    let orderId = "";
    let finished = false;
    let checkoutOpened = false;
    let activeToken = csrfToken;
    try {
      activeToken = await ensureCsrfToken();
      const order = await checkoutOrder(addressId, activeToken, promotionCode);
      orderId = order.orderId;
      setCart((currentCart) => ({ ...currentCart, checkoutPending: true }));
      await loadRazorpayCheckout();

      const checkout = new window.Razorpay({
        key: order.keyId,
        amount: order.amount,
        currency: order.currency,
        name: "ShopSphere",
        description: "Secure order payment",
        order_id: order.orderId,
        handler: (response) => {
          if (finished) return;
          finished = true;
          void confirmPayment(response, activeToken);
        },
        modal: {
          ondismiss: () => {
            if (finished) return;
            finished = true;
            void closeCheckout(order.orderId, "CANCELLED", undefined, activeToken);
          },
        },
        theme: { color: "#176b55" },
      });

      checkout.on("payment.failed", (failure) => {
        if (finished) return;
        finished = true;
        void closeCheckout(
          order.orderId,
          "FAILED",
          failure?.error?.metadata?.payment_id,
          activeToken,
        );
      });
      setCheckoutOpen(false);
      setCartOpen(true);
      checkout.open();
      checkoutOpened = true;
    } catch (requestError) {
      if (orderId && !finished) {
        finished = true;
        await closeCheckout(orderId, "CANCELLED", undefined, activeToken);
        setCartError(requestError.message);
      } else {
        setCartError(requestError.message);
      }
    } finally {
      if (!checkoutOpened) setCheckoutLoading(false);
    }
  }

  function decreaseCartItem(item) {
    if (item.quantity <= 1) {
      return changeCart(
        (cartItem) => removeCartItem(cartItem.productId, csrfToken),
        item,
      );
    }
    return changeCart(
      (cartItem) => updateCartItem(cartItem.productId, cartItem.quantity - 1, csrfToken),
      item,
    );
  }

  async function signOut() {
    try {
      await logoutAccount(csrfToken);
      setUser(null);
      setCart(EMPTY_CART);
      setOrdersPage(EMPTY_ORDERS_PAGE);
      setCsrfToken("");
      setCartOpen(false);
      setOrdersOpen(false);
      setSessionNotice("");
    } catch (requestError) {
      if (handleCartAuthenticationError(requestError)) return;
      setSessionNotice(requestError.message);
    }
  }

  return (
    <div className="storefront">
      <Navbar
        categories={categories}
        selectedCategoryId={selectedCategoryId}
        onSelectCategory={chooseCategory}
        query={query}
        onQueryChange={setQuery}
        user={user}
        loading={loading}
        onRefresh={refreshStore}
        onSignOut={signOut}
        cartCount={cart.itemCount}
        onOpenCart={() => {
          if (!user) {
            requireAuthentication();
            return;
          }
          setOrdersOpen(false);
          setCartError("");
          setCartNotice("");
          setCartOpen(true);
        }}
        orderCount={ordersPage.totalElements}
        onOpenOrders={openOrders}
      />

      <main>
        <div className="storefront__content">
          <PromoRow
            promotions={promotions}
            featuredProduct={products[0]}
            onSelectPromotion={explorePromotion}
          />
          <CategoryShowcase
            categories={categories}
            selectedCategoryId={selectedCategoryId}
            onSelectCategory={chooseCategory}
          />

          <section className="catalog-access" aria-label="Account and catalog status">
            {user ? (
              <div className="connected-panel">
                <span className="connection__dot" aria-hidden="true" />
                <span>Signed in as {user.email}. Your cart is private to your account.</span>
              </div>
            ) : (
              <div className="connected-panel">
                <span className="connection__dot" aria-hidden="true" />
                <span>Browse products as a guest. Sign in to add items to an account cart.</span>
                <a className="text-button" href={getAuthPageUrl("login", currentStorePath())}>Log in</a>
                <a className="text-button" href={getAuthPageUrl("register", currentStorePath())}>Register</a>
              </div>
            )}
            {sessionNotice && <p className="error-message" role="status">{sessionNotice}</p>}
            {error && <p className="error-message" role="alert">{error}</p>}
          </section>

          <RecommendedDeals
            products={products}
            onProductSelect={setActiveProductId}
          />

          <section className="products-section" id="products" aria-labelledby="products-title">
            <div className="section-heading">
              <div>
                <span className="section-eyebrow">
                  {activeCollection ? activeCollection.eyebrow : "THE FASHION COLLECTION"}
                </span>
                <h2 id="products-title">
                  {activeCollection
                    ? activeCollection.title
                    : selectedCategory
                      ? selectedCategory.name
                      : "Shop fashion"}
                </h2>
              </div>
              <div className="section-heading__actions">
                {(activeCollection || selectedCategory) && (
                  <button
                    className="collection-clear-button"
                    type="button"
                    onClick={() => {
                      setActiveCollection(null);
                      setSelectedCategoryId(null);
                    }}
                  >
                    {activeCollection ? "Back to fashion" : "Show all"}
                  </button>
                )}
                {!loading && (
                  <span className="section-caption">
                    {filteredProducts.length} {filteredProducts.length === 1 ? "item" : "items"}
                  </span>
                )}
              </div>
            </div>

            {loading && (
              <div className="catalog-state" role="status">
                <span className="spinner" />
                <p>Loading your catalog…</p>
              </div>
            )}

            {!loading && !error && products.length === 0 && (
              <div className="catalog-state">
                <h3>No fashion products are available yet</h3>
                <p>Only shirts, pants, shoes, sunglasses, and watches are shown in this collection.</p>
              </div>
            )}

            {!loading && products.length > 0 && filteredProducts.length === 0 && (
              <div className="catalog-state">
                <h3>No matching products</h3>
                <p>Try a different search or category.</p>
              </div>
            )}

            {!loading && filteredProducts.length > 0 && (
              <>
                <div className="product-grid">
                  {visibleProducts.map((product) => (
                    <ProductCard
                      key={product.id}
                      product={product}
                      onSelect={setActiveProductId}
                      onAddToCart={addProductToCart}
                      cartQuantity={
                        cart.items.find((item) => String(item.productId) === String(product.id))?.quantity || 0
                      }
                    />
                  ))}
                </div>
                {hasMoreProducts && (
                  <div className="products-load-more" ref={loadMoreSentinelRef}>
                    <span className="products-load-more__status">
                      Showing {visibleProducts.length} of {filteredProducts.length} items
                    </span>
                    <button
                      type="button"
                      className="button--secondary"
                      onClick={() =>
                        setVisibleCount((current) =>
                          Math.min(current + PRODUCTS_PAGE_INCREMENT, filteredProducts.length),
                        )
                      }
                    >
                      Load more products
                    </button>
                  </div>
                )}
              </>
            )}
          </section>
        </div>
      </main>

      <footer className="store-footer">
        <a className="brand brand--footer" href="/" aria-label="ShopSphere home">
          <span className="brand__mark" aria-hidden="true">S</span>
          <span>shopsphere</span>
        </a>
        <span>Thoughtful finds for everyday living.</span>
      </footer>

      <Suspense fallback={null}>
        {activeProductId !== null && (
          <ProductDetailDialog
            productId={activeProductId}
            onClose={() => setActiveProductId(null)}
            onAddToCart={addProductToCart}
            onBuyNow={buyProductNow}
            cartQuantity={
              cart.items.find((item) => String(item.productId) === String(activeProductId))?.quantity || 0
            }
          />
        )}
        {cartOpen && (
          <CartDrawer
            open={cartOpen}
            cart={cart}
            loading={cartLoading}
            checkoutLoading={checkoutLoading}
            error={cartError}
            notice={cartNotice}
            promotionCode={promotionCode}
            onPromotionCodeChange={setPromotionCode}
            onClose={() => setCartOpen(false)}
            onIncrease={(item) => changeCart(
              (cartItem) => updateCartItem(cartItem.productId, cartItem.quantity + 1, csrfToken),
              item,
            )}
            onDecrease={decreaseCartItem}
            onRemove={(item) => changeCart(
              (cartItem) => removeCartItem(cartItem.productId, csrfToken),
              item,
            )}
            onCheckout={openCheckoutFlow}
            onCancelPendingCheckout={cancelPendingCheckout}
          />
        )}
        {checkoutOpen && (
          <CheckoutModal
            open={checkoutOpen}
            cart={cart}
            csrfToken={csrfToken}
            ensureCsrfToken={ensureCsrfToken}
            promotionCode={promotionCode}
            onPromotionCodeChange={setPromotionCode}
            checkoutLoading={checkoutLoading}
            error={cartError}
            onClose={() => {
              setCheckoutOpen(false);
              setCartOpen(true);
            }}
            onProceedToPayment={startCheckout}
            onAuthError={handleCartAuthenticationError}
          />
        )}
        {ordersOpen && (
          <OrdersDrawer
            open={ordersOpen}
            ordersPage={ordersPage}
            loading={ordersLoading}
            error={ordersError}
            onClose={() => setOrdersOpen(false)}
            onRefresh={() => loadOrders(ordersPage.page || 0)}
            onPageChange={(nextPage) => loadOrders(nextPage)}
            onAuthError={handleCartAuthenticationError}
          />
        )}
        {authChoiceOpen && (
          <AuthChoiceDialog
            open={authChoiceOpen}
            returnTo={authReturnTo}
            productName={authPromptProduct}
            purpose={authPurpose}
            onClose={() => setAuthChoiceOpen(false)}
          />
        )}
        <ChatbotWidget
          csrfToken={csrfToken}
          ensureCsrfToken={ensureCsrfToken}
          user={user}
        />
      </Suspense>
    </div>
  );
}
