"use strict";

const screen = document.querySelector("#screen");
const nav = document.querySelector("#nav");
const errorBox = document.querySelector("#error");
const noticeBox = document.querySelector("#notice");
let state;
let receipt;
let view = "catalog";
let busy = false;

const money = cents => "S/ " + (cents / 100).toFixed(2);
const escapeHtml = value => String(value).replace(/[&<>"']/g, char =>
  ({"&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;"})[char]);
const cartLines = () => state.products.filter(item => state.cart[item.id] > 0);
const total = () => cartLines().reduce((sum, item) => sum + item.price * state.cart[item.id], 0);

async function request(path, data) {
  const options = data === undefined ? {} : {
    method: "POST", headers: {"Content-Type":"application/json"}, body: JSON.stringify(data)
  };
  const response = await fetch("/api/" + path, {...options, cache:"no-store"});
  const result = await response.json();
  if (!response.ok) throw new Error(result.error || "No se pudo completar la operación.");
  return result;
}

function message(box, text = "") {
  box.textContent = text;
  box.hidden = !text;
}

function renderNav() {
  const account = state.user
    ? '<span id="account">' + escapeHtml(state.user) + '</span><button id="logout" class="link">Salir</button>'
    : '<button id="open-login" class="link" data-view="login">Ingresar</button><button id="open-register" class="link" data-view="register">Crear cuenta</button>';
  const count = Object.values(state.cart).reduce((sum, qty) => sum + qty, 0);
  nav.innerHTML = account + '<button id="open-cart" class="cart-button" data-view="cart"><svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M5 8h14l1 13H4L5 8Z"/><path d="M8 8V6a4 4 0 0 1 8 0v2"/></svg>Carrito <span id="cart-count">' + count + '</span></button>';
}

function catalog() {
  const cards = state.products.map(item => {
    const id = escapeHtml(item.id);
    return '<article class="card"><div class="art"><img src="/productos/' + id + '.webp" alt="">' +
      '</div><span class="category">' + escapeHtml(item.category) + '</span><h3>' + escapeHtml(item.name) +
      '</h3><div class="buy"><strong>' + money(item.price) + '</strong><button class="primary" id="add-' + id +
      '" data-add="' + id + '" aria-label="Agregar ' + escapeHtml(item.name) + '">Agregar +</button></div></article>';
  }).join("");
  return '<div class="hero"><h1>Ropa casual<br><em>para cada día.</em></h1><div class="hero-art" aria-hidden="true"></div></div><div class="section-title"><h2>El catálogo</h2><small>' + state.products.length + ' productos</small></div><div class="grid">' + cards + '</div>';
}

function panel(title, content) {
  return '<div class="panel"><button class="back" data-view="catalog">← Catálogo</button><h1 class="page-title">' + title + '</h1>' + content + '</div>';
}

function auth(register) {
  const title = register ? "Crear cuenta" : "Iniciar sesión";
  return panel(title, '<form id="auth-form"><label class="field">Correo electrónico<input id="email" type="email" required autocomplete="email" maxlength="254"></label><label class="field">Contraseña<input id="password" type="password" required maxlength="256" autocomplete="' +
    (register ? 'new-password' : 'current-password') + '"' + (register ? ' minlength="8"' : '') + '>' +
    (register ? '<small>Usa al menos 8 caracteres.</small>' : '') + '</label><button id="submit-auth" class="primary">' + title + '</button></form>');
}

function cart() {
  if (!cartLines().length) return panel("Tu carrito", '<p>Tu carrito está vacío.</p><button class="primary" data-view="catalog">Explorar catálogo</button>');
  const rows = cartLines().map(item => {
    const id = escapeHtml(item.id);
    return '<div class="cart-row"><div><strong>' + escapeHtml(item.name) + '</strong><small>' + money(item.price) +
      ' por unidad</small></div><div class="stepper"><button data-delta="-1" data-id="' + id + '" aria-label="Restar una unidad de ' + escapeHtml(item.name) +
      '">−</button><span id="qty-' + id + '">' + state.cart[item.id] + '</span><button data-delta="1" data-id="' + id +
      '" aria-label="Sumar una unidad de ' + escapeHtml(item.name) + '">+</button></div></div>';
  }).join("");
  return panel("Tu carrito", rows + '<div class="total">Total<strong id="cart-total">' + money(total()) + '</strong></div><button class="primary" id="open-checkout" data-view="checkout">Continuar al checkout</button>');
}

function checkout() {
  const summary = cartLines().map(item => '<div class="cart-row"><span>' + escapeHtml(item.name) + ' × ' + state.cart[item.id] +
    '</span><strong>' + money(item.price * state.cart[item.id]) + '</strong></div>').join("");
  return panel("Confirmar compra", summary + '<div class="total">Total<strong>' + money(total()) +
    '</strong></div><form id="checkout-form"><label class="field">Dirección de entrega<textarea id="address" required minlength="5" maxlength="250" rows="3"></textarea></label><button class="primary" id="place-order">Confirmar pedido</button></form>');
}

function confirmation() {
  return panel("Pedido confirmado", '<p class="confirmation">Código de pedido <strong id="order-code">' + escapeHtml(receipt.order) +
    '</strong></p><div class="total">Total del pedido<strong id="order-total">' + money(receipt.total) +
    '</strong></div><button class="primary" data-view="catalog">Volver al catálogo</button>');
}

function render() {
  renderNav();
  const pages = {catalog, login:() => auth(false), register:() => auth(true), cart, checkout, confirmation};
  screen.innerHTML = pages[view]();
}

function navigate(next, note = "") {
  view = next;
  message(errorBox);
  message(noticeBox, note);
  render();
  window.scrollTo(0, 0);
}

async function refresh() {
  state = await request("state");
}

async function perform(callback) {
  if (busy) return;
  busy = true;
  message(errorBox);
  message(noticeBox);
  try {
    await callback();
  } catch (err) {
    message(errorBox, err.message);
  } finally {
    busy = false;
  }
}

document.addEventListener("click", event => {
  const button = event.target.closest("button");
  if (!button || busy || !state) return;
  if (button.dataset.view) {
    navigate(button.dataset.view);
    return;
  }
  if (button.id !== "logout" && !button.dataset.add && !button.dataset.delta) return;
  perform(async () => {
    if (button.id === "logout") {
      await request("logout", {});
      await refresh();
      navigate("catalog", "Sesión cerrada.");
    } else if (button.dataset.add || button.dataset.delta) {
      if (!state.user) {
        navigate("login", "Inicia sesión para agregar productos al carrito.");
        return;
      }
      const id = button.dataset.add || button.dataset.id;
      await request("cart", {id, quantity:(state.cart[id] || 0) + Number(button.dataset.delta || 1)});
      await refresh();
      navigate(view, button.dataset.add ? "Producto agregado al carrito." : "Carrito actualizado.");
    }
  });
});

document.addEventListener("submit", event => {
  event.preventDefault();
  perform(async () => {
    if (event.target.id === "auth-form") {
      const register = view === "register";
      const email = document.querySelector("#email").value.trim();
      const password = document.querySelector("#password").value;
      await request(view, {email, password});
      await refresh();
      navigate(register ? "login" : "catalog", register ? "Cuenta creada. Ya puedes iniciar sesión." : "Sesión iniciada.");
    } else if (event.target.id === "checkout-form") {
      const address = document.querySelector("#address").value.trim();
      receipt = await request("checkout", {address});
      await refresh();
      navigate("confirmation");
    }
  });
});

perform(async () => {
  await refresh();
  render();
});
