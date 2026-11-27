(function () {
  const API = 'http://localhost:8080/api';
  const REMEMBER_EMAIL_KEY = 'rememberedEmail';

  const ROLE_MAP = {
    admin: 'admin-panel.html',
    manager: 'manager-panel.html',
    worker: 'worker-panel.html',
    customer: 'customer-panel.html',
    delivery: 'delivery-panel.html'
  };

  // Shared UI elements
  const authHeading = document.getElementById('authHeading');
  const authSubtitle = document.getElementById('authSubtitle');
  const footerRoleHint = document.getElementById('footerRoleHint');
  const tabLoginBtn = document.getElementById('tabLoginBtn');
  const tabRegisterBtn = document.getElementById('tabRegisterBtn');
  const msgBox = document.getElementById('msg');
  const orderIntentNotice = document.getElementById('orderIntentNotice');

  // Login elements
  const form = document.getElementById('loginForm');
  const emailInput = document.getElementById('email');
  const passwordInput = document.getElementById('password');
  const rememberCheckbox = document.getElementById('rememberMe');
  const togglePasswordBtn = document.getElementById('togglePasswordBtn');
  const loginBtn = document.getElementById('loginBtn');
  const loginSpinner = document.getElementById('loginSpinner');
  const loginBtnText = document.getElementById('loginBtnText');
  const emailError = document.getElementById('emailError');
  const passwordError = document.getElementById('passwordError');

  // Registration elements
  const regForm = document.getElementById('registerForm');
  const regNameInput = document.getElementById('regName');
  const regEmailInput = document.getElementById('regEmail');
  const regPhoneInput = document.getElementById('regPhone');
  const regPasswordInput = document.getElementById('regPassword');
  const regConfirmInput = document.getElementById('regConfirmPassword');
  const toggleRegPasswordBtn = document.getElementById('toggleRegPasswordBtn');
  const registerBtn = document.getElementById('registerBtn');
  const registerSpinner = document.getElementById('registerSpinner');
  const registerBtnText = document.getElementById('registerBtnText');
  const regNameError = document.getElementById('regNameError');
  const regEmailError = document.getElementById('regEmailError');
  const regPhoneError = document.getElementById('regPhoneError');
  const regPasswordError = document.getElementById('regPasswordError');
  const regConfirmError = document.getElementById('regConfirmError');

  let isSubmitting = false;

  const params = new URLSearchParams(window.location.search);
  if (params.get('intent') === 'order' && orderIntentNotice) {
    let itemName = '';
    try {
      itemName = sessionStorage.getItem('pendingOrderProduct') || '';
    } catch (e) {}
    orderIntentNotice.textContent = itemName
      ? 'Sign in or register as a Customer to place your order for "' + itemName + '".'
      : 'Sign in or register as a Customer to place your order.';
    orderIntentNotice.style.display = 'block';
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

  function showMessage(type, text) {
    if (!text) {
      msgBox.innerHTML = '';
      return;
    }
    const div = document.createElement('div');
    div.className = type === 'success' ? 'msg' : 'err';
    div.textContent = text;
    msgBox.innerHTML = '';
    msgBox.appendChild(div);
  }

  function setFieldError(inputEl, errorEl, message) {
    if (message) {
      inputEl.classList.add('input-invalid');
      errorEl.textContent = message;
    } else {
      inputEl.classList.remove('input-invalid');
      errorEl.textContent = '';
    }
  }

  function switchAuthMode(mode) {
    showMessage('', '');
    if (mode === 'register') {
      tabLoginBtn.classList.remove('active');
      tabRegisterBtn.classList.add('active');
      tabLoginBtn.setAttribute('aria-selected', 'false');
      tabRegisterBtn.setAttribute('aria-selected', 'true');
      form.style.display = 'none';
      regForm.style.display = 'block';
      authHeading.textContent = 'Customer Registration';
      authSubtitle.textContent = 'Create a customer account to browse and order electronics.';
      footerRoleHint.textContent = 'Customer registration only. Staff accounts are created by Admin.';
    } else {
      tabRegisterBtn.classList.remove('active');
      tabLoginBtn.classList.add('active');
      tabRegisterBtn.setAttribute('aria-selected', 'false');
      tabLoginBtn.setAttribute('aria-selected', 'true');
      regForm.style.display = 'none';
      form.style.display = 'block';
      authHeading.textContent = 'Welcome Back';
      authSubtitle.textContent = 'Sign in to access your dashboard.';
      footerRoleHint.textContent = 'Your account role is identified automatically upon sign in.';
    }
  }

  tabLoginBtn.addEventListener('click', function () {
    switchAuthMode('login');
  });

  tabRegisterBtn.addEventListener('click', function () {
    switchAuthMode('register');
  });

  if (params.get('mode') === 'register') {
    switchAuthMode('register');
  }

  function setLoading(loading) {
    isSubmitting = loading;
    loginBtn.disabled = loading;
    loginSpinner.style.display = loading ? 'inline-block' : 'none';
    loginBtnText.textContent = loading ? 'Signing in...' : 'Login';
  }

  function setRegisterLoading(loading) {
    isSubmitting = loading;
    registerBtn.disabled = loading;
    registerSpinner.style.display = loading ? 'inline-block' : 'none';
    registerBtnText.textContent = loading ? 'Creating Account...' : 'Create Customer Account';
  }

  function validateInputs() {
    const email = emailInput.value.trim();
    const password = passwordInput.value;
    let valid = true;

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!email) {
      setFieldError(emailInput, emailError, 'Please enter your email address.');
      valid = false;
    } else if (!emailRegex.test(email)) {
      setFieldError(emailInput, emailError, 'Please enter a valid email address.');
      valid = false;
    } else {
      setFieldError(emailInput, emailError, '');
    }

    if (!password || !password.trim()) {
      setFieldError(passwordInput, passwordError, 'Please enter your password.');
      valid = false;
    } else {
      setFieldError(passwordInput, passwordError, '');
    }

    return valid;
  }

  function validateRegisterInputs() {
    const name = regNameInput.value.trim();
    const email = regEmailInput.value.trim();
    const phone = regPhoneInput.value.trim();
    const password = regPasswordInput.value;
    const confirm = regConfirmInput.value;
    let valid = true;

    if (!name) {
      setFieldError(regNameInput, regNameError, 'Please enter your full name.');
      valid = false;
    } else if (name.includes(',')) {
      setFieldError(regNameInput, regNameError, 'Name cannot contain commas.');
      valid = false;
    } else {
      setFieldError(regNameInput, regNameError, '');
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!email) {
      setFieldError(regEmailInput, regEmailError, 'Please enter your email address.');
      valid = false;
    } else if (!emailRegex.test(email)) {
      setFieldError(regEmailInput, regEmailError, 'Please enter a valid email address.');
      valid = false;
    } else if (email.includes(',')) {
      setFieldError(regEmailInput, regEmailError, 'Email cannot contain commas.');
      valid = false;
    } else {
      setFieldError(regEmailInput, regEmailError, '');
    }

    const digits = phone.replace(/[^0-9]/g, '');
    if (!phone) {
      setFieldError(regPhoneInput, regPhoneError, 'Please enter your mobile number.');
      valid = false;
    } else if (digits.length < 10) {
      setFieldError(regPhoneInput, regPhoneError, 'Enter a valid mobile number (at least 10 digits).');
      valid = false;
    } else if (phone.includes(',')) {
      setFieldError(regPhoneInput, regPhoneError, 'Mobile number cannot contain commas.');
      valid = false;
    } else {
      setFieldError(regPhoneInput, regPhoneError, '');
    }

    if (!password || password.length < 4) {
      setFieldError(regPasswordInput, regPasswordError, 'Password must be at least 4 characters.');
      valid = false;
    } else if (password.includes(',')) {
      setFieldError(regPasswordInput, regPasswordError, 'Password cannot contain commas.');
      valid = false;
    } else {
      setFieldError(regPasswordInput, regPasswordError, '');
    }

    if (!confirm || confirm !== password) {
      setFieldError(regConfirmInput, regConfirmError, 'Passwords do not match.');
      valid = false;
    } else {
      setFieldError(regConfirmInput, regConfirmError, '');
    }

    return valid;
  }

  function storeSessionAndRedirect(data, fallbackEmail) {
    const roleKey = String(data.role || '').trim().toLowerCase();
    const targetPage = ROLE_MAP[roleKey];
    if (!data.token || !targetPage) {
      return false;
    }

    localStorage.setItem('token', data.token);
    localStorage.setItem('role', data.role);
    localStorage.setItem('userId', data.userId);
    localStorage.setItem('userName', data.name);
    localStorage.setItem('userEmail', data.email || fallbackEmail);
    localStorage.setItem('warehouseId', data.warehouseId !== undefined ? data.warehouseId : 0);
    localStorage.setItem('userPhone', data.phone || '');

    let pendingProdId = '';
    try {
      pendingProdId = sessionStorage.getItem('pendingOrderProductId') || '';
      sessionStorage.removeItem('pendingOrderProductId');
      sessionStorage.removeItem('pendingOrderProduct');
    } catch (storageErr) {}

    if (roleKey === 'customer' && pendingProdId) {
      window.location.href = 'order.html?productId=' + encodeURIComponent(pendingProdId);
      return true;
    }

    window.location.href = targetPage;
    return true;
  }

  // Restore remembered email (never passwords)
  const savedEmail = localStorage.getItem(REMEMBER_EMAIL_KEY);
  if (savedEmail) {
    emailInput.value = savedEmail;
    rememberCheckbox.checked = true;
  }

  // Clear inline field errors on input
  emailInput.addEventListener('input', function () {
    if (emailError.textContent) setFieldError(emailInput, emailError, '');
  });
  passwordInput.addEventListener('input', function () {
    if (passwordError.textContent) setFieldError(passwordInput, passwordError, '');
  });
  regNameInput.addEventListener('input', function () {
    if (regNameError.textContent) setFieldError(regNameInput, regNameError, '');
  });
  regEmailInput.addEventListener('input', function () {
    if (regEmailError.textContent) setFieldError(regEmailInput, regEmailError, '');
  });
  regPhoneInput.addEventListener('input', function () {
    if (regPhoneError.textContent) setFieldError(regPhoneInput, regPhoneError, '');
  });
  regPasswordInput.addEventListener('input', function () {
    if (regPasswordError.textContent) setFieldError(regPasswordInput, regPasswordError, '');
  });
  regConfirmInput.addEventListener('input', function () {
    if (regConfirmError.textContent) setFieldError(regConfirmInput, regConfirmError, '');
  });

  // Show/Hide password toggles
  togglePasswordBtn.addEventListener('click', function () {
    const isHidden = passwordInput.type === 'password';
    passwordInput.type = isHidden ? 'text' : 'password';
    togglePasswordBtn.textContent = isHidden ? 'Hide' : 'Show';
    togglePasswordBtn.setAttribute('aria-label', isHidden ? 'Hide password' : 'Show password');
    togglePasswordBtn.setAttribute('aria-pressed', isHidden ? 'true' : 'false');
  });

  toggleRegPasswordBtn.addEventListener('click', function () {
    const isHidden = regPasswordInput.type === 'password';
    regPasswordInput.type = isHidden ? 'text' : 'password';
    toggleRegPasswordBtn.textContent = isHidden ? 'Hide' : 'Show';
    toggleRegPasswordBtn.setAttribute('aria-label', isHidden ? 'Hide password' : 'Show password');
    toggleRegPasswordBtn.setAttribute('aria-pressed', isHidden ? 'true' : 'false');
  });

  // Example credential quick-fill buttons
  document.querySelectorAll('.fill-demo-btn').forEach(function (btn) {
    btn.addEventListener('click', function () {
      switchAuthMode('login');
      emailInput.value = btn.getAttribute('data-email') || '';
      passwordInput.value = btn.getAttribute('data-pass') || '';
      setFieldError(emailInput, emailError, '');
      setFieldError(passwordInput, passwordError, '');
      showMessage('', '');
      emailInput.focus();
    });
  });

  // Redirect already-authenticated users if their token is valid on the backend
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
      const target = ROLE_MAP[roleKey];
      if (target) {
        localStorage.setItem('role', user.role || roleKey);
        if (user.id) localStorage.setItem('userId', user.id);
        if (user.name) localStorage.setItem('userName', user.name);
        if (user.email) localStorage.setItem('userEmail', user.email);
        if (user.warehouseId !== undefined) localStorage.setItem('warehouseId', user.warehouseId);
        if (user.phone !== undefined) localStorage.setItem('userPhone', user.phone);
        window.location.href = target;
      }
    } catch (err) {
      // Backend offline
    }
  }

  // Centralized login submission
  form.addEventListener('submit', async function (e) {
    e.preventDefault();
    if (isSubmitting) return;

    showMessage('', '');
    if (!validateInputs()) return;

    const email = emailInput.value.trim();
    const password = passwordInput.value;

    setLoading(true);

    try {
      const res = await fetch(API + '/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: email, password: password })
      });

      let data = {};
      try {
        data = await res.json();
      } catch (parseErr) {
        data = {};
      }

      if (!res.ok) {
        showMessage('error', data.error || 'Invalid email or password.');
        setLoading(false);
        return;
      }

      if (rememberCheckbox.checked) {
        localStorage.setItem(REMEMBER_EMAIL_KEY, email);
      } else {
        localStorage.removeItem(REMEMBER_EMAIL_KEY);
      }

      if (!storeSessionAndRedirect(data, email)) {
        showMessage('error', 'Login succeeded, but account role is unrecognized.');
        setLoading(false);
      }
    } catch (err) {
      showMessage(
        'error',
        'Cannot connect to server (http://localhost:8080). Please make sure the Java backend is running.'
      );
      setLoading(false);
    }
  });

  // Direct customer self-registration submission
  regForm.addEventListener('submit', async function (e) {
    e.preventDefault();
    if (isSubmitting) return;

    showMessage('', '');
    if (!validateRegisterInputs()) return;

    const name = regNameInput.value.trim();
    const email = regEmailInput.value.trim();
    const phone = regPhoneInput.value.trim();
    const password = regPasswordInput.value;

    setRegisterLoading(true);

    try {
      const res = await fetch(API + '/register', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name: name, email: email, phone: phone, password: password })
      });

      let data = {};
      try {
        data = await res.json();
      } catch (parseErr) {
        data = {};
      }

      if (!res.ok) {
        showMessage('error', data.error || 'Registration failed.');
        setRegisterLoading(false);
        return;
      }

      if (!storeSessionAndRedirect(data, email)) {
        showMessage('error', 'Registration completed, please sign in.');
        setRegisterLoading(false);
        switchAuthMode('login');
      }
    } catch (err) {
      showMessage(
        'error',
        'Cannot connect to server (http://localhost:8080). Please make sure the Java backend is running.'
      );
      setRegisterLoading(false);
    }
  });

  checkExistingSession();
})();
