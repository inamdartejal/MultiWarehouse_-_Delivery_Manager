(function () {
  const API = 'http://localhost:8080/api';
  const ROLE_DASHBOARDS = {
    admin: 'pages/admin-panel.html',
    manager: 'pages/manager-panel.html',
    worker: 'pages/worker-panel.html',
    customer: 'pages/customer-panel.html',
    delivery: 'pages/delivery-panel.html'
  };

  const WAREHOUSE_NAMES = {
    1: 'Warehouse Alpha (Mumbai)',
    2: 'Warehouse Beta (Pune)'
  };

  // Public Electronics Warehouse Inventory (shown without login; synced live from /api/products if signed in)
  let catalogProducts = [
    { id: 1, name: 'Bluetooth Headphones', price: 2499.0, stockQty: 45, warehouseId: 1, category: 'Electronics' },
    { id: 2, name: 'Wireless Mouse', price: 1200.0, stockQty: 79, warehouseId: 1, category: 'Electronics' },
    { id: 3, name: 'USB Docking Station', price: 3500.0, stockQty: 35, warehouseId: 2, category: 'Electronics' },
    { id: 4, name: 'Mechanical Keyboard', price: 4500.0, stockQty: 19, warehouseId: 2, category: 'Electronics' },
    { id: 5, name: 'Power Bank 20000mAh', price: 1800.0, stockQty: 59, warehouseId: 1, category: 'Electronics' },
    { id: 6, name: 'RGB Wireless Gaming Mouse', price: 3499.0, stockQty: 28, warehouseId: 1, category: 'Peripherals' }
  ];

  let authenticatedRole = null;

  // Mobile navigation toggle
  const navToggle = document.getElementById('navToggle');
  const navMenu = document.getElementById('navMenu');

  if (navToggle && navMenu) {
    navToggle.addEventListener('click', function () {
      const isOpen = navMenu.classList.toggle('open');
      navToggle.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
    });

    navMenu.querySelectorAll('a').forEach(function (link) {
      link.addEventListener('click', function () {
        navMenu.classList.remove('open');
        navToggle.setAttribute('aria-expanded', 'false');
      });
    });
  }

  function clearAuthStorage() {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    localStorage.removeItem('userId');
    localStorage.removeItem('userName');
    localStorage.removeItem('userEmail');
    localStorage.removeItem('warehouseId');
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function updateSummaryStats() {
    const totalSkus = catalogProducts.length;
    const totalUnits = catalogProducts.reduce(function (sum, p) { return sum + Number(p.stockQty || 0); }, 0);
    const whIds = new Set(catalogProducts.map(function (p) { return p.warehouseId; }));

    const statWh = document.getElementById('statWarehouses');
    const statProd = document.getElementById('statProducts');
    const statUnits = document.getElementById('statUnits');
    if (statWh) statWh.textContent = String(Math.max(2, whIds.size));
    if (statProd) statProd.textContent = String(totalSkus);
    if (statUnits) statUnits.textContent = String(totalUnits);

    const wh1 = catalogProducts.filter(function (p) { return Number(p.warehouseId) === 1; });
    const wh2 = catalogProducts.filter(function (p) { return Number(p.warehouseId) === 2; });

    const wh1Skus = document.getElementById('wh1Skus');
    const wh1Units = document.getElementById('wh1Units');
    const wh2Skus = document.getElementById('wh2Skus');
    const wh2Units = document.getElementById('wh2Units');

    if (wh1Skus) wh1Skus.textContent = String(wh1.length);
    if (wh1Units) wh1Units.textContent = String(wh1.reduce(function (s, p) { return s + Number(p.stockQty || 0); }, 0));
    if (wh2Skus) wh2Skus.textContent = String(wh2.length);
    if (wh2Units) wh2Units.textContent = String(wh2.reduce(function (s, p) { return s + Number(p.stockQty || 0); }, 0));
  }

  function renderCatalog() {
    const tbody = document.getElementById('publicCatalogTable');
    const searchInput = document.getElementById('catalogSearch');
    const warehouseSelect = document.getElementById('catalogWarehouse');
    const categorySelect = document.getElementById('catalogCategory');
    if (!tbody) return;

    const query = searchInput ? searchInput.value.trim().toLowerCase() : '';
    const whFilter = warehouseSelect ? warehouseSelect.value : 'ALL';
    const category = categorySelect ? categorySelect.value : 'ALL';

    const filtered = catalogProducts.filter(function (p) {
      const matchesQuery = !query ||
        String(p.name).toLowerCase().includes(query) ||
        String(p.category).toLowerCase().includes(query);
      const matchesWh = whFilter === 'ALL' || String(p.warehouseId) === whFilter;
      const matchesCat = category === 'ALL' || p.category === category;
      return matchesQuery && matchesWh && matchesCat;
    });

    tbody.innerHTML = '';

    if (filtered.length === 0) {
      tbody.innerHTML = '<tr><td colspan="7">No matching products found in the selected warehouse.</td></tr>';
      return;
    }

    filtered.forEach(function (p) {
      const tr = document.createElement('tr');
      const whLabel = WAREHOUSE_NAMES[p.warehouseId] || ('Warehouse #' + p.warehouseId);
      let stockHtml = '';
      if (p.stockQty <= 0) {
        stockHtml = '<span class="stock-out">Out of Stock</span>';
      } else if (p.stockQty < 10) {
        stockHtml = '<span class="stock-low">' + p.stockQty + ' (Low Stock)</span>';
      } else {
        stockHtml = '<span class="stock-ok">' + p.stockQty + ' units</span>';
      }

      tr.innerHTML =
        '<td>#' + escapeHtml(p.id) + '</td>' +
        '<td><strong>' + escapeHtml(p.name) + '</strong></td>' +
        '<td>' + escapeHtml(p.category) + '</td>' +
        '<td><span class="hub-pill">' + escapeHtml(whLabel) + '</span></td>' +
        '<td>&#8377;' + Number(p.price).toLocaleString('en-IN') + '</td>' +
        '<td>' + stockHtml + '</td>' +
        '<td><button type="button" class="small green order-cta-btn" data-product="' + escapeHtml(p.name) + '">Order</button></td>';

      tbody.appendChild(tr);
    });

    tbody.querySelectorAll('.order-cta-btn').forEach(function (btn) {
      btn.addEventListener('click', function () {
        handleOrderClick(btn.getAttribute('data-product'));
      });
    });
  }

  function handleOrderClick(productName) {
    const msgEl = document.getElementById('catalogMsg');

    if (authenticatedRole === 'customer') {
      window.location.href = 'pages/customer-panel.html';
      return;
    }

    if (authenticatedRole && ROLE_DASHBOARDS[authenticatedRole]) {
      if (msgEl) {
        msgEl.innerHTML =
          '<div class="err">You are currently signed in as <strong>' +
          escapeHtml(authenticatedRole) +
          '</strong>. Please sign out and log in with a Customer account to place orders.</div>';
      }
      return;
    }

    // Not signed in: redirect to centralized login page before ordering
    try {
      sessionStorage.setItem('pendingOrderProduct', productName || '');
    } catch (e) {}
    window.location.href = 'pages/login.html?intent=order';
  }

  const catalogSearch = document.getElementById('catalogSearch');
  const catalogWarehouse = document.getElementById('catalogWarehouse');
  const catalogCategory = document.getElementById('catalogCategory');
  if (catalogSearch) catalogSearch.addEventListener('input', renderCatalog);
  if (catalogWarehouse) catalogWarehouse.addEventListener('change', renderCatalog);
  if (catalogCategory) catalogCategory.addEventListener('change', renderCatalog);

  updateSummaryStats();
  renderCatalog();

  function syncFilterOptions(products) {
    const catSelect = document.getElementById('catalogCategory');
    if (catSelect) {
      const current = catSelect.value;
      const seen = new Set(['ALL']);
      const categories = [];
      products.forEach(function (p) {
        if (p.category && !seen.has(p.category)) {
          seen.add(p.category);
          categories.push(p.category);
        }
      });
      catSelect.innerHTML = '<option value="ALL">All Categories</option>';
      categories.forEach(function (cat) {
        const opt = document.createElement('option');
        opt.value = cat;
        opt.textContent = cat;
        catSelect.appendChild(opt);
      });
      if (seen.has(current)) catSelect.value = current;
    }
  }

  // Check if an existing session token in localStorage is valid on the backend
  async function checkExistingSession() {
    const token = localStorage.getItem('token');
    if (!token) return;

    try {
      const res = await fetch(API + '/me', {
        method: 'GET',
        headers: { Authorization: token }
      });

      if (res.status === 401) {
        clearAuthStorage();
        return;
      }

      if (!res.ok) return;

      const user = await res.json();
      const roleKey = String(user.role || localStorage.getItem('role') || '').trim().toLowerCase();
      const dashboardPath = ROLE_DASHBOARDS[roleKey];
      if (!dashboardPath) return;

      authenticatedRole = roleKey;

      const banner = document.getElementById('sessionBanner');
      const bannerText = document.getElementById('sessionBannerText');
      const dashboardLink = document.getElementById('sessionDashboardLink');
      const logoutBtn = document.getElementById('sessionLogoutBtn');
      const catalogNotice = document.getElementById('catalogNotice');

      if (banner && bannerText && dashboardLink) {
        const displayName = user.name || localStorage.getItem('userName') || 'User';
        bannerText.textContent = 'Signed in as ' + displayName + ' (' + roleKey + ')';
        dashboardLink.href = dashboardPath;
        banner.style.display = 'block';
      }

      if (catalogNotice && roleKey === 'customer') {
        catalogNotice.innerHTML = 'Signed in as Customer &mdash; click <strong>Order</strong> to continue in your Customer Panel.';
      }

      if (logoutBtn) {
        logoutBtn.addEventListener('click', function () {
          fetch(API + '/logout', {
            method: 'POST',
            headers: { Authorization: token }
          }).catch(function () {});
          clearAuthStorage();
          authenticatedRole = null;
          if (banner) banner.style.display = 'none';
          if (catalogNotice) {
            catalogNotice.innerHTML = 'Click <strong>Order</strong> to sign in and place an order.';
          }
        });
      }

      // Sync live warehouse stock from backend while authenticated
      const prodRes = await fetch(API + '/products', {
        method: 'GET',
        headers: { Authorization: token }
      });
      if (prodRes.ok) {
        const liveProducts = await prodRes.json();
        if (Array.isArray(liveProducts) && liveProducts.length > 0) {
          catalogProducts = liveProducts;
          syncFilterOptions(liveProducts);
          updateSummaryStats();
          renderCatalog();
        }
      }
    } catch (e) {
      // Backend offline or unreachable; public catalog remains usable
    }
  }

  checkExistingSession();
})();
