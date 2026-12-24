// Library Management System - frontend logic
// Author: Chaitanya
// Talks to the Spring Boot REST API under /api

const API = "/api";
const $ = (id) => document.getElementById(id);
const esc = (v) => String(v ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const today = () => new Date().toISOString().slice(0, 10);
const state = { books: [], page: 0, totalPages: 0, members: [] };

/* ---------- helper: call the backend ---------- */
async function call(path, options = {}) {
  const config = { ...options };
  if (options.body) config.headers = { "Content-Type": "application/json" };
  const res = await fetch(API + path, config);
  if (res.status === 204) return null;
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) throw new Error((data && data.message) || "Request failed (" + res.status + ")");
  return data;
}

function toast(message, type = "success") {
  const el = document.createElement("div");
  el.className = "toast " + type;
  el.textContent = message;
  $("toasts").appendChild(el);
  setTimeout(() => el.remove(), 3800);
}

function statusOf(r) {
  if (r.status === "RETURNED") return ['<span class="tag ok">Returned</span>'];
  if (r.dueDate < today()) return ['<span class="tag bad">Overdue</span>'];
  return ['<span class="tag warn">Borrowed</span>'];
}
const emptyRow = (cols, msg) => '<tr><td class="empty" colspan="' + cols + '">' + esc(msg || "Nothing to show yet.") + "</td></tr>";

/* ---------- navigation ---------- */
function show(page) {
  document.querySelectorAll(".page").forEach((p) => p.classList.toggle("active", p.id === "page-" + page));
  document.querySelectorAll("#nav button").forEach((b) => b.classList.toggle("active", b.dataset.page === page));
  if (page === "dashboard") loadDashboard();
  if (page === "books") loadBooks();
  if (page === "members") loadMembers();
  if (page === "borrow") loadBorrowPage();
  if (page === "history") loadHistory();
}
document.querySelectorAll("#nav button").forEach((b) => b.addEventListener("click", () => show(b.dataset.page)));
document.querySelectorAll("[data-close]").forEach((b) => b.addEventListener("click", () => $(b.dataset.close).close()));

/* ---------- dashboard ---------- */
async function loadDashboard() {
  try {
    const [books, members, active, overdue, all] = await Promise.all([
      call("/books?page=0&size=1"), call("/members"), call("/borrowings/active"),
      call("/borrowings/overdue"), call("/borrowings"),
    ]);
    $("sBooks").textContent = books.totalElements;
    $("sMembers").textContent = members.length;
    $("sActive").textContent = active.length;
    $("sOverdue").textContent = overdue.length;
    const recent = all.slice(0, 6);
    $("recentBody").innerHTML = recent.length
      ? recent.map((r) => "<tr><td>" + esc(r.bookTitle) + "</td><td>" + esc(r.memberName) + "</td><td>" + esc(r.borrowDate) + "</td><td>" + statusOf(r)[0] + "</td></tr>").join("")
      : emptyRow(4, "No borrowing activity yet.");
  } catch (e) { toast(e.message, "error"); }
}

/* ---------- books ---------- */
async function loadBooks() {
  try {
    const search = encodeURIComponent($("bookSearch").value.trim());
    const data = await call("/books?search=" + search + "&page=" + state.page + "&size=8&sortBy=title");
    state.books = data.content;
    state.totalPages = data.totalPages;
    $("booksBody").innerHTML = data.content.length
      ? data.content.map((b) => "<tr><td><b>" + esc(b.title) + "</b></td><td>" + esc(b.author) + "</td><td>" + esc(b.isbn) + "</td>" +
          '<td><span class="tag ' + (b.availableCopies > 0 ? "ok" : "bad") + '">' + b.availableCopies + "</span></td><td>" + b.totalCopies + "</td>" +
          '<td><button class="small" data-edit="' + b.id + '">Edit</button> <button class="small del" data-del="' + b.id + '">Delete</button></td></tr>').join("")
      : emptyRow(6, "No books found.");
    $("pageInfo").textContent = "Page " + (data.totalPages ? state.page + 1 : 0) + " of " + data.totalPages;
    $("prevPage").disabled = state.page <= 0;
    $("nextPage").disabled = state.page + 1 >= data.totalPages;
    document.querySelectorAll("[data-edit]").forEach((b) => b.addEventListener("click", () => openBookDialog(Number(b.dataset.edit))));
    document.querySelectorAll("[data-del]").forEach((b) => b.addEventListener("click", () => deleteBook(Number(b.dataset.del))));
  } catch (e) { toast(e.message, "error"); }
}
let searchTimer;
$("bookSearch").addEventListener("input", () => { clearTimeout(searchTimer); searchTimer = setTimeout(() => { state.page = 0; loadBooks(); }, 300); });
$("prevPage").addEventListener("click", () => { state.page--; loadBooks(); });
$("nextPage").addEventListener("click", () => { state.page++; loadBooks(); });
$("addBookBtn").addEventListener("click", () => openBookDialog());

function openBookDialog(id) {
  const b = state.books.find((x) => x.id === id);
  $("bookForm").reset();
  $("bookId").value = b ? b.id : "";
  $("bookDialogTitle").textContent = b ? "Edit book" : "Add book";
  if (b) { $("bookTitle").value = b.title; $("bookAuthor").value = b.author; $("bookIsbn").value = b.isbn; $("bookCopies").value = b.totalCopies; }
  $("bookDialog").showModal();
}
$("bookForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const id = $("bookId").value;
  const body = JSON.stringify({
    title: $("bookTitle").value.trim(), author: $("bookAuthor").value.trim(),
    isbn: $("bookIsbn").value.trim(), totalCopies: Number($("bookCopies").value),
  });
  try {
    await call(id ? "/books/" + id : "/books", { method: id ? "PUT" : "POST", body });
    $("bookDialog").close();
    toast(id ? "Book updated." : "Book added.");
    loadBooks();
  } catch (err) { toast(err.message, "error"); }
});
async function deleteBook(id) {
  if (!confirm("Delete this book?")) return;
  try { await call("/books/" + id, { method: "DELETE" }); toast("Book deleted."); loadBooks(); }
  catch (e) { toast(e.message, "error"); }
}

/* ---------- members ---------- */
async function loadMembers() {
  try {
    state.members = await call("/members");
    renderMembers();
  } catch (e) { toast(e.message, "error"); }
}
function renderMembers() {
  const q = $("memberSearch").value.trim().toLowerCase();
  const list = state.members.filter((m) => (m.name + " " + m.email).toLowerCase().includes(q));
  $("membersBody").innerHTML = list.length
    ? list.map((m) => "<tr><td>" + m.id + "</td><td><b>" + esc(m.name) + "</b></td><td>" + esc(m.email) + "</td><td>" + esc(m.phone || "-") + "</td><td>" + esc(m.joinedDate) +
        '</td><td><button class="small del" data-delmember="' + m.id + '">Delete</button></td></tr>').join("")
    : emptyRow(6, "No members found.");
  document.querySelectorAll("[data-delmember]").forEach((b) => b.addEventListener("click", () => deleteMember(Number(b.dataset.delmember))));
}
$("memberSearch").addEventListener("input", renderMembers);
$("addMemberBtn").addEventListener("click", () => { $("memberForm").reset(); $("memberDialog").showModal(); });
$("memberForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const body = JSON.stringify({ name: $("memberName").value.trim(), email: $("memberEmail").value.trim(), phone: $("memberPhone").value.trim() });
  try {
    await call("/members", { method: "POST", body });
    $("memberDialog").close();
    toast("Member registered.");
    loadMembers();
  } catch (err) { toast(err.message, "error"); }
});
async function deleteMember(id) {
  if (!confirm("Delete this member?")) return;
  try { await call("/members/" + id, { method: "DELETE" }); toast("Member deleted."); loadMembers(); }
  catch (e) { toast(e.message, "error"); }
}

/* ---------- borrow / return ---------- */
async function loadBorrowPage() {
  try {
    const [members, books, active] = await Promise.all([
      call("/members"), call("/books?page=0&size=200&sortBy=title"), call("/borrowings/active"),
    ]);
    $("borrowMember").innerHTML = '<option value="">Select member</option>' + members.map((m) => '<option value="' + m.id + '">' + esc(m.name) + " (ID " + m.id + ")</option>").join("");
    const available = books.content.filter((b) => b.availableCopies > 0);
    $("borrowBook").innerHTML = '<option value="">Select book</option>' + available.map((b) => '<option value="' + b.id + '">' + esc(b.title) + " - " + b.availableCopies + " left</option>").join("");
    $("activeBody").innerHTML = active.length
      ? active.map((r) => "<tr><td>#" + r.recordId + "</td><td><b>" + esc(r.bookTitle) + "</b></td><td>" + esc(r.memberName) + "</td><td>" + esc(r.borrowDate) + "</td><td>" + esc(r.dueDate) +
          "</td><td>" + statusOf(r)[0] + '</td><td><button class="small" data-return="' + r.recordId + '">Return</button></td></tr>').join("")
      : emptyRow(7, "No books are currently borrowed.");
    document.querySelectorAll("[data-return]").forEach((b) => b.addEventListener("click", () => returnBook(Number(b.dataset.return))));
  } catch (e) { toast(e.message, "error"); }
}
$("borrowForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const body = JSON.stringify({ bookId: Number($("borrowBook").value), memberId: Number($("borrowMember").value) });
  try {
    const r = await call("/borrowings", { method: "POST", body });
    toast("Borrowed '" + r.bookTitle + "'. Due on " + r.dueDate + ".");
    loadBorrowPage();
  } catch (err) { toast(err.message, "error"); }
});
async function returnBook(recordId) {
  try {
    const r = await call("/borrowings/" + recordId + "/return", { method: "PUT" });
    toast(r.fine > 0 ? "Returned late. Fine: " + r.fine : "Returned on time. No fine.");
    loadBorrowPage();
  } catch (e) { toast(e.message, "error"); }
}

/* ---------- history ---------- */
async function loadHistory() {
  const mode = $("historyMode").value;
  try {
    let data = [];
    if (mode === "member") {
      if (!$("historyMember").options.length) {
        const members = await call("/members");
        $("historyMember").innerHTML = members.map((m) => '<option value="' + m.id + '">' + esc(m.name) + " (ID " + m.id + ")</option>").join("");
      }
      if ($("historyMember").value) data = await call("/borrowings/member/" + $("historyMember").value);
    } else {
      data = await call(mode === "overdue" ? "/borrowings/overdue" : "/borrowings");
    }
    $("historyBody").innerHTML = data.length
      ? data.map((r) => "<tr><td>#" + r.recordId + "</td><td><b>" + esc(r.bookTitle) + "</b></td><td>" + esc(r.memberName) + "</td><td>" + esc(r.borrowDate) + "</td><td>" + esc(r.dueDate) +
          "</td><td>" + esc(r.returnDate || "-") + "</td><td>" + r.fine + "</td><td>" + statusOf(r)[0] + "</td></tr>").join("")
      : emptyRow(8, "No records found.");
  } catch (e) { toast(e.message, "error"); }
}
$("historyMode").addEventListener("change", () => { $("historyMember").hidden = $("historyMode").value !== "member"; loadHistory(); });
$("historyMember").addEventListener("change", loadHistory);

loadDashboard();
