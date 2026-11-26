"use strict";

const API = "/api";
const state = { view: "dashboard", components: [], categories: [], projects: [], selectedProject: null, editing: null, toastTimer: null };
const titleByView = { dashboard: "Resumen", componentes: "Inventario", proyectos: "Proyectos", categorias: "Categorías" };
const dialog = document.querySelector("#edit-dialog");
const editForm = document.querySelector("#edit-form");

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, character => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[character]);
}

async function api(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    headers: { ...(options.body ? { "Content-Type": "application/json" } : {}), ...(options.headers || {}) }
  });
  if (response.status === 204) return null;
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(payload.message || `Error HTTP ${response.status}`);
  return payload;
}

function notify(message, error = false) {
  const toast = document.querySelector("#toast");
  toast.textContent = message;
  toast.classList.toggle("error", error);
  toast.classList.add("visible");
  clearTimeout(state.toastTimer);
  state.toastTimer = setTimeout(() => toast.classList.remove("visible"), 3200);
}

function statusBadge(status) {
  const labels = { PLANIFICACION: "Planificación", EN_PROGRESO: "En progreso", COMPLETADO: "Completado", PAUSADO: "Pausado" };
  return `<span class="badge badge-status-${escapeHtml(status.toLowerCase())}">${escapeHtml(labels[status] || status)}</span>`;
}

function money(value) {
  return new Intl.NumberFormat("es-ES", { style: "currency", currency: "EUR" }).format(Number(value || 0));
}

function formatDate(value) {
  if (!value) return "Sin fecha";
  return new Intl.DateTimeFormat("es-ES", { day: "2-digit", month: "short", year: "numeric" }).format(new Date(`${value.slice(0, 10)}T12:00:00`));
}

function emptyTable(message, columns = 1) {
  return `<table><tbody><tr><td class="empty-state" colspan="${columns}">${escapeHtml(message)}</td></tr></tbody></table>`;
}

function componentRows(items, includeActions = false) {
  if (!items.length) return emptyTable("No hay componentes que mostrar.", includeActions ? 6 : 5);
  return `<table><thead><tr><th>COMPONENTE</th><th>CATEGORÍA</th><th>STOCK</th><th>PRECIO</th><th>ESTADO</th>${includeActions ? "<th></th>" : ""}</tr></thead><tbody>${items.map(item => `
    <tr><td class="product-cell"><strong>${escapeHtml(item.name)}</strong><small class="sku">${escapeHtml(item.sku)}</small></td>
    <td>${escapeHtml(item.categoryName)}</td><td><span class="stock-value ${item.lowStock ? "low" : ""}">${item.stock}</span><small class="sku"> mín. ${item.minimumStock}</small></td>
    <td>${money(item.unitPrice)}</td><td><span class="badge ${item.lowStock ? "badge-low" : "badge-ok"}">${item.lowStock ? "Reponer" : "Disponible"}</span></td>
    ${includeActions ? `<td><div class="row-actions"><button class="icon-button" type="button" data-action="edit-component" data-id="${item.id}" aria-label="Editar ${escapeHtml(item.name)}">Editar</button><button class="icon-button danger" type="button" data-action="delete-component" data-id="${item.id}" aria-label="Eliminar ${escapeHtml(item.name)}">Eliminar</button></div></td>` : ""}</tr>`).join("")}</tbody></table>`;
}

function projectRows(items) {
  if (!items.length) return emptyTable("Todavía no hay proyectos registrados.", 5);
  return `<table><thead><tr><th>PROYECTO</th><th>RESPONSABLE</th><th>ESTADO</th><th>FECHA INICIO</th><th>MATERIALES</th><th></th></tr></thead><tbody>${items.map(project => `
    <tr><td class="project-cell"><strong>${escapeHtml(project.name)}</strong><small class="sku">${escapeHtml(project.code)}</small></td><td>${escapeHtml(project.owner)}</td>
    <td>${statusBadge(project.status)}</td><td>${formatDate(project.startDate)}</td><td>${(project.components || []).length} componentes</td>
    <td><div class="row-actions"><button class="icon-button" type="button" data-action="show-materials" data-id="${project.id}">Lista BOM</button><button class="icon-button" type="button" data-action="edit-project" data-id="${project.id}">Editar</button><button class="icon-button danger" type="button" data-action="delete-project" data-id="${project.id}">Eliminar</button></div></td></tr>`).join("")}</tbody></table>`;
}

function renderDashboard(data) {
  const values = [data.componentCount, data.lowStockCount, data.projectCount, data.activeProjectCount];
  document.querySelectorAll("#dashboard-metrics .metric-value").forEach((element, index) => element.textContent = values[index]);
  document.querySelector("#low-stock-list").innerHTML = data.lowStockComponents.length
    ? componentRows(data.lowStockComponents.slice(0, 6)) : `<div class="empty-state">Todo en orden: no hay componentes bajo el mínimo.</div>`;
  document.querySelector("#recent-projects-list").innerHTML = data.recentProjects.length
    ? data.recentProjects.map(project => `<article class="recent-item"><span class="recent-mark">⌘</span><div class="recent-copy"><strong>${escapeHtml(project.name)}</strong><small>${escapeHtml(project.code)} · ${escapeHtml(project.owner)}</small></div>${statusBadge(project.status)}</article>`).join("")
    : `<div class="empty-state">Aún no hay proyectos.</div>`;
}

async function loadDashboard() {
  try { renderDashboard(await api("/dashboard")); } catch (error) { notify(error.message, true); }
}

async function loadCategories() {
  state.categories = await api("/categorias");
  const table = document.querySelector("#categories-table");
  table.innerHTML = state.categories.length ? `<table><thead><tr><th>CATEGORÍA</th><th>DESCRIPCIÓN</th><th>ESTANTERÍA</th><th>CREADA</th><th></th></tr></thead><tbody>${state.categories.map(category => `
    <tr><td class="product-cell"><strong>${escapeHtml(category.name)}</strong></td><td>${escapeHtml(category.description || "—")}</td><td><span class="sku">${escapeHtml(category.shelfLocation)}</span></td><td>${formatDate(category.createdAt)}</td>
    <td><div class="row-actions"><button class="icon-button" type="button" data-action="edit-category" data-id="${category.id}">Editar</button><button class="icon-button danger" type="button" data-action="delete-category" data-id="${category.id}">Eliminar</button></div></td></tr>`).join("")}</tbody></table>` : emptyTable("Aún no hay categorías.", 5);
}

async function loadComponents(search = "") {
  const query = search.trim() ? `?search=${encodeURIComponent(search.trim())}` : "";
  state.components = await api(`/componentes${query}`);
  document.querySelector("#components-table").innerHTML = componentRows(state.components, true);
  document.querySelector("#component-count").textContent = `${state.components.length} componente${state.components.length === 1 ? "" : "s"}`;
}

async function loadProjects() {
  state.projects = await api("/proyectos");
  document.querySelector("#projects-table").innerHTML = projectRows(state.projects);
  if (state.selectedProject) {
    const updated = state.projects.find(project => project.id === state.selectedProject);
    if (updated) await showMaterials(updated);
    else closeMaterials();
  }
}

async function loadView(view) {
  if (view === "dashboard") await loadDashboard();
  if (view === "componentes") {
    try { await loadCategories(); await loadComponents(document.querySelector("#component-search").value); }
    catch (error) { notify(error.message, true); }
  }
  if (view === "categorias") {
    try { await loadCategories(); } catch (error) { notify(error.message, true); }
  }
  if (view === "proyectos") {
    try { await loadProjects(); await loadComponents(); } catch (error) { notify(error.message, true); }
  }
}

function navigate(view) {
  if (!titleByView[view]) view = "dashboard";
  state.view = view;
  document.querySelectorAll(".view").forEach(section => section.classList.toggle("active", section.id === `view-${view}`));
  document.querySelectorAll("[data-view-link]").forEach(link => link.classList.toggle("active", link.dataset.viewLink === view));
  document.querySelector("#page-title").textContent = titleByView[view];
  if (location.hash !== `#${view}`) history.replaceState(null, "", `#${view}`);
  loadView(view);
}

function field(name, label, type, value = "", options = {}) {
  const full = options.full ? " full" : "";
  const required = options.required ? " required" : "";
  const maxlength = options.maxlength ? ` maxlength="${options.maxlength}"` : "";
  const min = options.min !== undefined ? ` min="${options.min}"` : "";
  if (type === "select") {
    return `<label class="form-field${full}">${label}<select name="${name}"${required}>${options.values.map(item => `<option value="${escapeHtml(item.value)}" ${String(value) === String(item.value) ? "selected" : ""}>${escapeHtml(item.label)}</option>`).join("")}</select></label>`;
  }
  if (type === "textarea") {
    return `<label class="form-field${full}">${label}<textarea name="${name}"${maxlength}${required}>${escapeHtml(value)}</textarea></label>`;
  }
  return `<label class="form-field${full}">${label}<input name="${name}" type="${type}" value="${escapeHtml(value)}"${required}${maxlength}${min}${options.step ? ` step="${options.step}"` : ""}></label>`;
}

function openEditor(type, record = null) {
  state.editing = { type, id: record?.id || null };
  const fields = document.querySelector("#dialog-fields");
  const names = { category: "categoría", component: "componente", project: "proyecto" };
  document.querySelector("#dialog-title").textContent = `${record ? "Editar" : "Nuevo"} ${names[type]}`;
  document.querySelector("#dialog-eyebrow").textContent = record ? "ACTUALIZAR REGISTRO" : "AÑADIR AL TALLER";
  if (type === "category") {
    fields.innerHTML = field("name", "Nombre", "text", record?.name, { required: true, maxlength: 80 }) +
      field("shelfLocation", "Ubicación de estantería", "text", record?.shelfLocation, { required: true, maxlength: 60 }) +
      field("description", "Descripción", "textarea", record?.description, { full: true, maxlength: 255 });
  } else if (type === "component") {
    const categoryOptions = state.categories.map(category => ({ value: category.id, label: category.name }));
    fields.innerHTML = field("sku", "SKU", "text", record?.sku, { required: true, maxlength: 40 }) +
      field("name", "Nombre", "text", record?.name, { required: true, maxlength: 120 }) +
      field("categoryId", "Categoría", "select", record?.categoryId || categoryOptions[0]?.value, { required: true, values: categoryOptions }) +
      field("unitPrice", "Precio unitario (€)", "number", record?.unitPrice ?? "0.00", { required: true, min: 0, step: "0.01" }) +
      field("stock", "Stock actual", "number", record?.stock ?? 0, { required: true, min: 0 }) +
      field("minimumStock", "Stock mínimo", "number", record?.minimumStock ?? 5, { required: true, min: 0 }) +
      field("specifications", "Especificaciones", "text", record?.specifications, { full: true, maxlength: 255 }) +
      field("description", "Descripción", "textarea", record?.description, { full: true });
  } else {
    const statuses = ["PLANIFICACION", "EN_PROGRESO", "COMPLETADO", "PAUSADO"].map(status => ({ value: status, label: ({ PLANIFICACION: "Planificación", EN_PROGRESO: "En progreso", COMPLETADO: "Completado", PAUSADO: "Pausado" })[status] }));
    fields.innerHTML = field("code", "Código", "text", record?.code, { required: true, maxlength: 30 }) +
      field("name", "Nombre", "text", record?.name, { required: true, maxlength: 120 }) +
      field("owner", "Responsable", "text", record?.owner, { required: true, maxlength: 100 }) +
      field("status", "Estado", "select", record?.status || "PLANIFICACION", { required: true, values: statuses }) +
      field("startDate", "Fecha de inicio", "date", record?.startDate || new Date().toISOString().slice(0, 10), { required: true }) +
      field("estimatedEndDate", "Fin estimado", "date", record?.estimatedEndDate || "") +
      field("description", "Descripción", "textarea", record?.description, { full: true });
  }
  dialog.showModal();
}

function formValue(form, name) {
  const value = form.elements.namedItem(name)?.value;
  return value == null || value === "" ? null : value;
}

function editorPayload(form, type) {
  if (type === "category") return { name: formValue(form, "name"), shelfLocation: formValue(form, "shelfLocation"), description: formValue(form, "description") };
  if (type === "component") return {
    sku: formValue(form, "sku"), name: formValue(form, "name"), description: formValue(form, "description"),
    stock: Number(formValue(form, "stock")), minimumStock: Number(formValue(form, "minimumStock")),
    unitPrice: Number(formValue(form, "unitPrice")), specifications: formValue(form, "specifications"), categoryId: Number(formValue(form, "categoryId"))
  };
  return { code: formValue(form, "code"), name: formValue(form, "name"), owner: formValue(form, "owner"),
    status: formValue(form, "status"), description: formValue(form, "description"), startDate: formValue(form, "startDate"),
    estimatedEndDate: formValue(form, "estimatedEndDate") };
}

async function saveEditor(event) {
  event.preventDefault();
  if (!state.editing) return;
  const { type, id } = state.editing;
  const endpoint = { category: "/categorias", component: "/componentes", project: "/proyectos" }[type];
  try {
    await api(`${endpoint}${id ? `/${id}` : ""}`, { method: id ? "PUT" : "POST", body: JSON.stringify(editorPayload(editForm, type)) });
    dialog.close();
    notify(id ? "Cambios guardados." : "Registro creado correctamente.");
    if (type === "category") await loadCategories();
    if (type === "component") await loadComponents(document.querySelector("#component-search").value);
    if (type === "project") await loadProjects();
    await loadDashboard();
  } catch (error) { notify(error.message, true); }
}

async function deleteRecord(type, id, label) {
  if (!window.confirm(`¿Eliminar ${label}? Esta acción no se puede deshacer.`)) return;
  const endpoint = { category: "/categorias", component: "/componentes", project: "/proyectos" }[type];
  try {
    await api(`${endpoint}/${id}`, { method: "DELETE" });
    notify("Registro eliminado.");
    if (type === "category") await loadCategories();
    if (type === "component") await loadComponents(document.querySelector("#component-search").value);
    if (type === "project") await loadProjects();
    await loadDashboard();
  } catch (error) { notify(error.message, true); }
}

async function showMaterials(project) {
  state.selectedProject = project.id;
  document.querySelector("#materials-panel").hidden = false;
  document.querySelector("#materials-heading").textContent = `Materiales · ${project.name}`;
  const select = document.querySelector("#material-component");
  select.innerHTML = state.components.map(component => `<option value="${component.id}">${escapeHtml(component.sku)} — ${escapeHtml(component.name)} (stock ${component.stock})</option>`).join("");
  const materials = await api(`/proyectos/${project.id}/componentes`);
  document.querySelector("#materials-table").innerHTML = materials.length ? `<table><thead><tr><th>COMPONENTE</th><th>CANTIDAD ASIGNADA</th><th>NOTAS</th><th></th></tr></thead><tbody>${materials.map(material => `
    <tr><td class="product-cell"><strong>${escapeHtml(material.componentName)}</strong><small class="sku">${escapeHtml(material.sku)}</small></td><td>${material.quantity}</td><td>${escapeHtml(material.notes || "—")}</td>
    <td><button class="icon-button danger" type="button" data-action="remove-material" data-project="${project.id}" data-id="${material.componentId}">Quitar</button></td></tr>`).join("")}</tbody></table>` : emptyTable("Todavía no hay componentes asignados.", 4);
}

function closeMaterials() {
  state.selectedProject = null;
  document.querySelector("#materials-panel").hidden = true;
}

async function submitMaterial(event) {
  event.preventDefault();
  const form = event.currentTarget;
  if (!state.selectedProject) return;
  const payload = { componentId: Number(formValue(form, "componentId")), quantity: Number(formValue(form, "quantity")), notes: formValue(form, "notes") };
  try {
    await api(`/proyectos/${state.selectedProject}/componentes`, { method: "POST", body: JSON.stringify(payload) });
    notify("Componente asignado a la lista BOM.");
    form.reset();
    await loadProjects();
  } catch (error) { notify(error.message, true); }
}

document.addEventListener("click", async event => {
  const viewLink = event.target.closest("[data-view-link]");
  if (viewLink) { event.preventDefault(); navigate(viewLink.dataset.viewLink); return; }
  const anchor = event.target.closest("a[href^='#']");
  if (anchor && !viewLink && titleByView[anchor.getAttribute("href").slice(1)]) { event.preventDefault(); navigate(anchor.getAttribute("href").slice(1)); return; }
  const button = event.target.closest("[data-action]");
  if (!button) return;
  const id = Number(button.dataset.id);
  try {
    switch (button.dataset.action) {
      case "new-category": await loadCategories(); openEditor("category"); break;
      case "new-component": await loadCategories(); openEditor("component"); break;
      case "new-project": openEditor("project"); break;
      case "edit-category": await loadCategories(); openEditor("category", state.categories.find(item => item.id === id)); break;
      case "edit-component": await loadCategories(); openEditor("component", state.components.find(item => item.id === id)); break;
      case "edit-project": openEditor("project", state.projects.find(item => item.id === id)); break;
      case "delete-category": await deleteRecord("category", id, "esta categoría"); break;
      case "delete-component": await deleteRecord("component", id, "este componente"); break;
      case "delete-project": await deleteRecord("project", id, "este proyecto"); break;
      case "show-materials": await showMaterials(state.projects.find(project => project.id === id)); break;
      case "remove-material": await api(`/proyectos/${button.dataset.project}/componentes/${id}`, { method: "DELETE" }); notify("Componente retirado del proyecto."); await loadProjects(); break;
      case "close-materials": closeMaterials(); break;
      case "close-dialog": dialog.close(); break;
      default: break;
    }
  } catch (error) { notify(error.message, true); }
});

editForm.addEventListener("submit", saveEditor);
document.querySelector("#material-form").addEventListener("submit", submitMaterial);
let searchTimer;
document.querySelector("#component-search").addEventListener("input", event => {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(() => loadComponents(event.target.value).catch(error => notify(error.message, true)), 250);
});
document.querySelector("#today-label").textContent = new Intl.DateTimeFormat("es-ES", { weekday: "short", day: "numeric", month: "short", year: "numeric" }).format(new Date());
navigate(location.hash.slice(1) || "dashboard");