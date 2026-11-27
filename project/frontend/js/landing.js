(function () {
  const { escapeHtml, buildFallbackProductSvg, getProductDescription, groupProductsByName } = window.AppUtils;
  const API = 'http://localhost:8080/api';
  const ROLE_DASHBOARDS = {
    admin: 'pages/admin-panel.html',
    manager: 'pages/manager-panel.html',
    worker: 'pages/worker-panel.html',
    customer: 'pages/customer-panel.html',
    delivery: 'pages/delivery-panel.html'
  };

  let catalogProducts = [];
  let warehousesList = [];
  let warehouseMap = {};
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
    localStorage.removeItem('userPhone');
  }

  function updateSummaryStats() {
    const statWh = document.getElementById('statWarehouses');
    const statProd = document.getElementById('statProducts');
    const statUnits = document.getElementById('statUnits');
    const uniqueProds = groupProductsByName(catalogProducts, warehouseMap);
    const totalUnits = catalogProducts.reduce(function (sum, p) { return sum + Number(p.stockQty || 0); }, 0);

    if (statWh) statWh.textContent = String(warehousesList.length);
    if (statProd) statProd.textContent = String(uniqueProds.length);
    if (statUnits) statUnits.textContent = String(totalUnits);
  }

  function renderWarehouseHubs() {
    const grid = document.getElementById('warehouseHubsGrid');
    if (!grid) return;

    if (warehousesList.length === 0) {
      grid.innerHTML = '<div class="empty-state-box">Warehouse data will appear once the backend server is running.</div>';
      return;
    }

    grid.innerHTML = '';
    warehousesList.forEach(function (w) {
      const whProducts = catalogProducts.filter(function (p) { return Number(p.warehouseId) === Number(w.id); });
      const totalUnits = whProducts.reduce(function (sum, p) { return sum + Number(p.stockQty || 0); }, 0);
      const cats = Array.from(new Set(whProducts.map(function (p) { return p.category; }).filter(Boolean)));
      const catSummary = cats.length > 0 ? cats.join(', ') : 'General Electronics Inventory';

      const card = document.createElement('article');
      card.className = 'hub-card';
      card.innerHTML =
        '<div class="hub-header">' +
          '<h3>' + escapeHtml(w.name) + '</h3>' +
          '<span class="hub-badge">Hub ' + escapeHtml(w.id) + ' &bull; ' + escapeHtml(w.location) + '</span>' +
        '</div>' +
        '<p class="hub-desc">Active electronics fulfillment hub handling ' + escapeHtml(catSummary) + '.</p>' +
        '<div class="hub-stats-row">' +
          '<span><strong>SKUs:</strong> ' + whProducts.length + '</span>' +
          '<span><strong>Units in Stock:</strong> ' + totalUnits + '</span>' +
          '<span><strong>Location:</strong> ' + escapeHtml(w.location) + '</span>' +
        '</div>';
      grid.appendChild(card);
    });
  }

  function syncFilterOptions() {
    const whSelect = document.getElementById('catalogWarehouse');
    if (whSelect) {
      const currentWh = whSelect.value;
      whSelect.innerHTML = '<option value="ALL">All Warehouses</option>';
      warehousesList.forEach(function (w) {
        const opt = document.createElement('option');
        opt.value = String(w.id);
        opt.textContent = w.name + ' (' + w.location + ')';
        whSelect.appendChild(opt);
      });
      if (currentWh && (currentWh === 'ALL' || warehouseMap[currentWh])) {
        whSelect.value = currentWh;
      }
    }

    const catSelect = document.getElementById('catalogCategory');
    if (catSelect) {
      const currentCat = catSelect.value;
      const seen = new Set(['ALL']);
      const categories = [];
      catalogProducts.forEach(function (p) {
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
      if (seen.has(currentCat)) catSelect.value = currentCat;
    }
  }

  function renderCatalog() {
    const grid = document.getElementById('publicCatalogGrid');
    const searchInput = document.getElementById('catalogSearch');
    const warehouseSelect = document.getElementById('catalogWarehouse');
    const categorySelect = document.getElementById('catalogCategory');
    if (!grid) return;

    const query = searchInput ? searchInput.value.trim().toLowerCase() : '';
    const whFilter = warehouseSelect ? warehouseSelect.value : 'ALL';
    const category = categorySelect ? categorySelect.value : 'ALL';

    const sourceList = (whFilter === 'ALL')
      ? groupProductsByName(catalogProducts, warehouseMap)
      : catalogProducts.filter(function (p) { return String(p.warehouseId) === whFilter; });

    const filtered = sourceList.filter(function (p) {
      const desc = getProductDescription(p).toLowerCase();
      const matchesQuery = !query ||
        String(p.name).toLowerCase().includes(query) ||
        String(p.category).toLowerCase().includes(query) ||
        desc.includes(query);
      const matchesCat = category === 'ALL' || p.category === category;
      return matchesQuery && matchesCat;
    });

    grid.innerHTML = '';

    if (filtered.length === 0) {
      grid.innerHTML = '<div class="empty-state-box">No electronics products match your current filter.</div>';
      return;
    }

    filtered.forEach(function (p) {
      const wh = warehouseMap[p.warehouseId];
      const whLabel = p.warehouseLabel
        ? p.warehouseLabel
        : (wh ? (wh.name + ' (' + wh.location + ')') : ('Warehouse ' + p.warehouseId));
      const fallbackSvg = buildFallbackProductSvg(p.name, p.category);
      const resolver = window.AppUtils && window.AppUtils.resolveProductImage;
      const customImg = resolver ? resolver(p.imageUrl) : (p.imageUrl ? p.imageUrl.trim() : '');
      const hasCustomImg = customImg.length > 0;
      const imgSrc = hasCustomImg ? customImg : fallbackSvg;

      let stockHtml = '';
      if (p.stockQty <= 0) {
        stockHtml = '<span class="stock-out">Out of Stock</span>';
      } else if (p.stockQty < 10) {
        stockHtml = '<span class="stock-low">' + p.stockQty + ' units left</span>';
      } else {
        stockHtml = '<span class="stock-ok">' + p.stockQty + ' in stock</span>';
      }

      const card = document.createElement('article');
      card.className = 'product-card';
      card.innerHTML =
        '<div class="product-card-media">' +
          '<img src="' + escapeHtml(imgSrc) + '" alt="' + escapeHtml(p.name) + '" data-fallback="' + escapeHtml(fallbackSvg) + '">' +
          '<span class="product-category-tag">' + escapeHtml(p.category) + '</span>' +
        '</div>' +
        '<div class="product-card-body">' +
          '<h3 class="product-card-title">' + escapeHtml(p.name) + '</h3>' +
          '<p class="product-card-desc">' + escapeHtml(getProductDescription(p)) + '</p>' +
          '<div class="product-card-meta">' +
            '<span class="hub-pill">' + escapeHtml(whLabel) + '</span>' +
            stockHtml +
          '</div>' +
          '<div class="product-card-footer">' +
            '<span class="product-price">&#8377;' + Number(p.price).toLocaleString('en-IN') + '</span>' +
            '<button type="button" class="small green order-cta-btn" data-id="' + escapeHtml(p.id) + '" data-product="' + escapeHtml(p.name) + '"' + (p.stockQty <= 0 ? ' disabled style="background:#95a5a6; cursor:not-allowed;"' : '') + '>' +
              (p.stockQty <= 0 ? 'Out of Stock' : 'Order') +
            '</button>' +
          '</div>' +
        '</div>';

      const imgEl = card.querySelector('img');
      if (imgEl) {
        imgEl.style.objectFit = 'contain';
        imgEl.style.padding = hasCustomImg ? '10px' : '18px';
        if (hasCustomImg && imgEl.parentElement) {
          imgEl.parentElement.style.background = '#ffffff';
        }
        imgEl.addEventListener('error', function () {
          imgEl.src = imgEl.getAttribute('data-fallback');
          imgEl.style.objectFit = 'contain';
          imgEl.style.padding = '18px';
        });
      }

      grid.appendChild(card);
    });

    grid.querySelectorAll('.order-cta-btn').forEach(function (btn) {
      btn.addEventListener('click', function () {
        handleOrderClick(btn.getAttribute('data-id'), btn.getAttribute('data-product'));
      });
    });
  }

  function handleOrderClick(productId, productName) {
    const msgEl = document.getElementById('catalogMsg');

    if (authenticatedRole === 'customer') {
      window.location.href = 'pages/order.html?productId=' + encodeURIComponent(productId);
      return;
    }

    if (authenticatedRole && ROLE_DASHBOARDS[authenticatedRole]) {
      if (msgEl) {
        msgEl.innerHTML =
          '<div class="err">You are currently signed in as <strong>' +
          escapeHtml(authenticatedRole) +
          '</strong>. Please sign out and sign in as a Customer to place orders.</div>';
      }
      return;
    }

    try {
      sessionStorage.setItem('pendingOrderProductId', productId || '');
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

  async function loadPublicCatalog() {
    const grid = document.getElementById('publicCatalogGrid');
    const msgEl = document.getElementById('catalogMsg');
    if (grid) {
      grid.innerHTML = '<div class="empty-state-box">Loading real-time warehouse inventory...</div>';
    }

    try {
      const res = await fetch(API + '/public/catalog');
      if (!res.ok) throw new Error('Failed to load catalog');
      const data = await res.json();

      catalogProducts = Array.isArray(data.products) ? data.products : [];
      warehousesList = Array.isArray(data.warehouses) ? data.warehouses : [];
      warehouseMap = {};
      warehousesList.forEach(function (w) { warehouseMap[w.id] = w; });

      syncFilterOptions();
      updateSummaryStats();
      renderWarehouseHubs();
      renderCatalog();
    } catch (err) {
      if (msgEl) {
        msgEl.innerHTML = '<div class="err">Unable to load live inventory. Please make sure the Java backend is running on http://localhost:8080.</div>';
      }
      if (grid) {
        grid.innerHTML = '<div class="empty-state-box">Backend server is offline. Start the server to view real-time warehouse products.</div>';
      }
      renderWarehouseHubs();
    }
  }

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
        catalogNotice.innerHTML = 'Signed in as Customer &mdash; click <strong>Order</strong> on any product card to proceed to checkout.';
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
            catalogNotice.innerHTML = 'Click <strong>Order</strong> to sign in and continue to checkout.';
          }
        });
      }
    } catch (e) {
      // Backend offline
    }
  }

  loadPublicCatalog();
  checkExistingSession();
})();
