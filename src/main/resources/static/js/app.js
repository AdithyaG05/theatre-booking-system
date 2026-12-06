const API = "/api/v1/theatre-bookings";
const ROW_LABELS = "ABCDEFGHIJ".split("");
const SEATS_PER_ROW = 10;
const MAX_SEATS_PER_BOOKING = 10;

const bodyEl = document.getElementById("bookingBody");
const infoEl = document.getElementById("resultInfo");
const alertArea = document.getElementById("alertArea");
const formAlert = document.getElementById("formAlert");
const form = document.getElementById("bookingForm");
const bookingModalEl = document.getElementById("bookingModal");
const modal = new bootstrap.Modal(bookingModalEl);
const ticketModal = new bootstrap.Modal(document.getElementById("ticketModal"));

const f = {
  id: document.getElementById("bookingId"),
  customerName: document.getElementById("customerName"),
  movieName: document.getElementById("movieName"),
  showDate: document.getElementById("showDate"),
  showTime: document.getElementById("showTime"),
  seatsBooked: document.getElementById("seatsBooked"),
};

// Seat class prices by row. The server sends the real prices with the seat map; these are only defaults.
let rowPrices = { A: 150, B: 150, C: 150, D: 250, E: 250, F: 250, G: 250, H: 250, I: 350, J: 350 };
function seatPrice(id) { return rowPrices[id[0]] || 0; }
function tierClass(row) {
  if ("ABC".includes(row)) return "tier-silver";
  if ("DEFGH".includes(row)) return "tier-gold";
  return "tier-platinum";
}
function renderPriceLegend() {
  document.getElementById("priceSilver").textContent = rowPrices.A;
  document.getElementById("priceGold").textContent = rowPrices.D;
  document.getElementById("pricePlatinum").textContent = rowPrices.I;
}

// Customer name: only capital and small letters (and spaces), blocked while typing
function restrictToLetters(input) {
  input.addEventListener("beforeinput", (e) => {
    if (e.data && !/^[A-Za-z ]+$/.test(e.data)) e.preventDefault();
  });
  // catches paste, drag-drop and autofill
  input.addEventListener("input", () => {
    const clean = input.value.replace(/[^A-Za-z ]/g, "");
    if (clean !== input.value) input.value = clean;
  });
}

function fillSelect(sel, items, placeholder, valueOf, labelOf) {
  sel.innerHTML = "";
  sel.add(new Option(placeholder, ""));
  items.forEach((i) => sel.add(new Option(labelOf(i), valueOf(i))));
}

function ensureOption(sel, value, label) {
  if (![...sel.options].some((o) => o.value === value)) sel.add(new Option(label, value));
  sel.value = value;
}

async function loadOptions() {
  try {
    const res = await fetch(`${API}/options`);
    if (!res.ok) throw new Error(await errorText(res));
    const o = await res.json();
    fillSelect(f.movieName, o.movies, "Select movie", (m) => m, (m) => m);
    fillSelect(document.getElementById("fMovie"), o.movies, "Any movie", (m) => m, (m) => m);
  } catch (e) {
    showAlert(alertArea, "danger", "Could not load movies and prices: " + e.message);
  }
}

let selected = new Set();   // seats the user has clicked
let booked = new Set();     // seats taken by other bookings for this show
let mapReady = false;
let mapTimer = null;

// ---------- helpers ----------
function showAlert(target, type, text) {
  target.innerHTML =
    `<div class="alert alert-${type} alert-dismissible fade show" role="alert">
       <span class="alert-text"></span>
       <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
     </div>`;
  target.querySelector(".alert-text").textContent = text;
  if (target === alertArea && type === "success") {
    setTimeout(() => { alertArea.innerHTML = ""; }, 4000);
  }
}

function money(v) {
  return Number(v).toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function seatCompare(a, b) {
  return a[0] === b[0] ? parseInt(a.slice(1), 10) - parseInt(b.slice(1), 10) : a.charCodeAt(0) - b.charCodeAt(0);
}

// Converts the server's structured JSON error into readable text
async function errorText(res) {
  try {
    const data = await res.json();
    if (data.errors) return Object.values(data.errors).join(". ");
    return data.message || `Request failed (${res.status})`;
  } catch {
    return `Request failed (${res.status})`;
  }
}

function timeLabel(t) {
  const [h, m] = t.split(":").map(Number);
  return `${((h + 11) % 12) + 1}:${String(m).padStart(2, "0")} ${h < 12 ? "AM" : "PM"}`;
}

// ---------- table ----------
function render(list, label) {
  bodyEl.innerHTML = "";
  infoEl.textContent = `${list.length} booking${list.length === 1 ? "" : "s"}${label ? " - " + label : ""}`;
  if (list.length === 0) {
    bodyEl.innerHTML = `<tr class="empty-row"><td colspan="9">No bookings found. Book tickets to add one.</td></tr>`;
    return;
  }
  list.forEach((b) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td class="c-ref"></td>
      <td class="c-name"></td>
      <td class="c-movie"></td>
      <td>${b.showDate}</td>
      <td>${timeLabel(b.showTime)}</td>
      <td><span class="badge seat-badge">${b.seatsBooked}</span> <small class="text-muted c-seats"></small></td>
      <td class="text-end">${money(b.unitPrice)}</td>
      <td class="text-end">${money(b.totalAmount)}</td>
      <td class="text-end text-nowrap">
        <button class="btn btn-sm btn-outline-secondary btn-ticket-view">Ticket</button>
        <button class="btn btn-sm btn-outline-dark btn-edit">Edit</button>
        <button class="btn btn-sm btn-outline-danger btn-del">Cancel</button>
      </td>`;
    tr.querySelector(".c-ref").textContent = b.bookingRef || b.bookingId;
    tr.querySelector(".c-name").textContent = b.customerName;
    tr.querySelector(".c-movie").textContent = b.movieName;
    tr.querySelector(".c-seats").textContent = b.seatNumbers || "";
    tr.querySelector(".btn-ticket-view").addEventListener("click", () => showTicket(b));
    tr.querySelector(".btn-edit").addEventListener("click", () => openEdit(b.bookingId));
    tr.querySelector(".btn-del").addEventListener("click", () => cancelBooking(b));
    bodyEl.appendChild(tr);
  });
}


// ---------- dashboard ----------
async function loadSummary() {
  try {
    const res = await fetch(`${API}/reports/summary`);
    if (!res.ok) throw new Error(await errorText(res));
    const s = await res.json();
    document.getElementById("statBookings").textContent = s.totalBookings;
    document.getElementById("statSeats").textContent = s.seatsSold;
    document.getElementById("statShows").textContent = s.shows;
    document.getElementById("statRevenue").textContent = "\u20B9" + money(s.revenue);
    const strip = document.getElementById("movieStrip");
    strip.innerHTML = "";
    s.byMovie.forEach((m) => {
      const chip = document.createElement("span");
      chip.className = "movie-chip";
      chip.textContent = `${m.movieName}: ${m.seats} seat${m.seats === 1 ? "" : "s"}, \u20B9${money(m.revenue)}`;
      strip.appendChild(chip);
    });
  } catch (e) {
    /* dashboard is optional - do not block the page */
  }
}

// ---------- API calls ----------
async function loadAll() {
  try {
    const res = await fetch(API);
    if (!res.ok) throw new Error(await errorText(res));
    const list = await res.json();
    render(list);
  } catch (e) {
    infoEl.textContent = "Could not load bookings";
    showAlert(alertArea, "danger", e.message);
  }
  loadSummary();
}

async function runReport(e) {
  e.preventDefault();
  const date = document.getElementById("fDate").value;
  const movie = document.getElementById("fMovie").value.trim();
  const customer = document.getElementById("fCustomer").value.trim();

  const params = new URLSearchParams();
  let path, label;
  if (date)          { path = "/reports/date";     params.set("showDate", date);         label = `date ${date}`; }
  else if (movie)    { path = "/reports/movie";    params.set("movieName", movie);       label = `movie "${movie}"`; }
  else if (customer) { path = "/reports/customer"; params.set("customerName", customer); label = `customer "${customer}"`; }
  else { showAlert(alertArea, "warning", "Enter a date, movie or customer to search."); return; }

  try {
    const res = await fetch(`${API}${path}?${params.toString()}`);
    if (!res.ok) throw new Error(await errorText(res));
    render(await res.json(), label);
  } catch (err) {
    showAlert(alertArea, "danger", err.message);
  }
}

async function openEdit(id) {
  try {
    const res = await fetch(`${API}/${id}`);
    if (!res.ok) throw new Error(await errorText(res));
    const b = await res.json();
    resetForm();
    document.getElementById("modalTitle").textContent = `Edit booking ${b.bookingRef}`;
    f.id.value = b.bookingId;
    f.customerName.value = b.customerName;
    ensureOption(f.movieName, b.movieName, b.movieName);
    f.showDate.value = b.showDate;
    if (![...f.showTime.options].some((o) => o.value === b.showTime)) {
      f.showTime.add(new Option(timeLabel(b.showTime), b.showTime));
    }
    f.showTime.value = b.showTime;
    selected = new Set(b.seatNumbers ? b.seatNumbers.split(",") : []);
    if (selected.size === 0) {
      showAlert(formAlert, "info", "This booking has no seat numbers yet. Pick seats on the map to update it.");
    }
    await loadSeatMap();
    modal.show();
  } catch (e) {
    showAlert(alertArea, "danger", e.message);
  }
}

async function cancelBooking(b) {
  if (!confirm(`Cancel booking ${b.bookingRef} for ${b.customerName}?`)) return;
  try {
    const res = await fetch(`${API}/${b.bookingId}`, { method: "DELETE" });
    // 204 No Content has no body - never call res.json() here
    if (res.status !== 204) throw new Error(await errorText(res));
    showAlert(alertArea, "success", `Booking ${b.bookingRef} cancelled. Seats are free again.`);
    loadAll();
  } catch (e) {
    showAlert(alertArea, "danger", e.message);
  }
}

async function saveBooking(e) {
  e.preventDefault();
  formAlert.innerHTML = "";
  form.classList.add("was-validated");
  if (!form.checkValidity()) return;
  if (selected.size === 0) {
    showAlert(formAlert, "warning", "Pick at least one seat on the seat map.");
    return;
  }

  const id = f.id.value;
  const seats = [...selected].sort(seatCompare);
  const payload = {
    customerName: f.customerName.value.trim(),
    movieName: f.movieName.value.trim(),
    showDate: f.showDate.value,
    showTime: f.showTime.value,
    seatsBooked: seats.length,
    seatNumbers: seats.join(","),
  };

  try {
    const res = await fetch(id ? `${API}/${id}` : API, {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) throw new Error(await errorText(res));
    const saved = await res.json();
    showAlert(alertArea, "success", id ? `Booking ${saved.bookingRef} updated.` : `Booking ${saved.bookingRef} confirmed.`);
    loadAll();
    // wait until the booking modal has closed, then show the ticket
    bookingModalEl.addEventListener("hidden.bs.modal", () => showTicket(saved), { once: true });
    modal.hide();
  } catch (err) {
    showAlert(formAlert, "danger", err.message);
    loadSeatMap(); // someone may have taken a seat meanwhile
  }
}

// ---------- ticket ----------
function showTicket(b) {
  document.getElementById("tkRef").textContent = b.bookingRef;
  document.getElementById("tkMovie").textContent = b.movieName;
  document.getElementById("tkDate").textContent = b.showDate;
  document.getElementById("tkTime").textContent = timeLabel(b.showTime);
  document.getElementById("tkSeats").textContent = b.seatNumbers
    ? b.seatNumbers.split(",").join(", ")
    : `${b.seatsBooked} seat${b.seatsBooked === 1 ? "" : "s"} (not assigned)`;
  document.getElementById("tkCustomer").textContent = b.customerName;
  document.getElementById("tkTotal").textContent = "\u20B9" + money(b.totalAmount);
  ticketModal.show();
}

// ---------- seat map ----------
function renderSeatMap() {
  const map = document.getElementById("seatMap");
  if (!mapReady) {
    map.innerHTML = `<p class="text-muted small mb-0 p-3">Choose movie, date and show time to see the seat map.</p>`;
    return;
  }
  map.innerHTML = "";
  ROW_LABELS.forEach((r) => {
    const row = document.createElement("div");
    row.className = "seat-row";
    const label = document.createElement("span");
    label.className = "row-label";
    label.textContent = r;
    row.appendChild(label);
    for (let n = 1; n <= SEATS_PER_ROW; n++) {
      const id = r + n;
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "seat " + tierClass(r);
      btn.textContent = n;
      btn.title = `${id} - \u20B9${seatPrice(id)}`;
      btn.setAttribute("aria-label", `Seat ${id}, rupees ${seatPrice(id)}`);
      if (booked.has(id)) {
        btn.classList.add("booked");
        btn.disabled = true;
      } else if (selected.has(id)) {
        btn.classList.add("selected");
        btn.setAttribute("aria-pressed", "true");
      }
      btn.addEventListener("click", () => toggleSeat(id));
      row.appendChild(btn);
    }
    map.appendChild(row);
  });
}

function toggleSeat(id) {
  formAlert.innerHTML = "";
  if (selected.has(id)) {
    selected.delete(id);
  } else {
    if (selected.size >= MAX_SEATS_PER_BOOKING) {
      showAlert(formAlert, "warning", `You can book at most ${MAX_SEATS_PER_BOOKING} seats at a time.`);
      return;
    }
    selected.add(id);
  }
  renderSeatMap();
  updateSelection();
}

function updateSelection() {
  const seats = [...selected].sort(seatCompare);
  f.seatsBooked.value = seats.length;
  const total = seats.reduce((sum, s) => sum + seatPrice(s), 0);
  document.getElementById("selectedList").textContent =
    seats.length ? `Selected: ${seats.join(", ")}` : "No seats selected.";
  document.getElementById("totalPreview").textContent = "\u20B9" + money(total);
}

async function loadSeatMap() {
  const hint = document.getElementById("seatHint");
  const movie = f.movieName.value.trim();
  const date = f.showDate.value;
  const time = f.showTime.value;
  mapReady = Boolean(movie && date && time);
  if (!mapReady) {
    booked = new Set();
    hint.textContent = "";
    renderSeatMap();
    updateSelection();
    return;
  }
  const params = new URLSearchParams({ movieName: movie, showDate: date, showTime: time });
  if (f.id.value) params.set("excludeId", f.id.value);
  try {
    const res = await fetch(`${API}/seats?${params.toString()}`);
    if (!res.ok) throw new Error(await errorText(res));
    const d = await res.json();
    if (d.rowPrices) { rowPrices = d.rowPrices; renderPriceLegend(); }
    booked = new Set(d.bookedSeats);
    selected.forEach((s) => { if (booked.has(s)) selected.delete(s); });
    hint.textContent = `${d.seatsLeft} of ${d.totalSeats} seats left for this show.`;
  } catch {
    hint.textContent = "Could not load seat availability.";
  }
  renderSeatMap();
  updateSelection();
}

function scheduleSeatMap() {
  clearTimeout(mapTimer);
  mapTimer = setTimeout(loadSeatMap, 300);
}

// ---------- form ----------
function resetForm() {
  form.reset();
  form.classList.remove("was-validated");
  formAlert.innerHTML = "";
  f.id.value = "";
  selected = new Set();
  booked = new Set();
  mapReady = false;
  document.getElementById("modalTitle").textContent = "Book tickets";
  document.getElementById("seatHint").textContent = "";
  renderSeatMap();
  updateSelection();
}

document.getElementById("btnNew").addEventListener("click", () => { resetForm(); modal.show(); });
document.getElementById("btnClear").addEventListener("click", () => {
  document.getElementById("reportForm").reset();
  loadAll();
});
document.getElementById("btnPrint").addEventListener("click", () => window.print());
document.getElementById("reportForm").addEventListener("submit", runReport);
form.addEventListener("submit", saveBooking);

["input", "change"].forEach((ev) => {
  f.movieName.addEventListener(ev, scheduleSeatMap);
  f.showDate.addEventListener(ev, scheduleSeatMap);
  f.showTime.addEventListener(ev, scheduleSeatMap);
});

restrictToLetters(f.customerName);
restrictToLetters(document.getElementById("fCustomer"));

resetForm();
loadOptions();
loadAll();
