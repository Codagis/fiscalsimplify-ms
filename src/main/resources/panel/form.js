const message = document.getElementById("message");
const toast = document.getElementById("toast");
const dialog = document.getElementById("dialog");
let toastTimer;

export const SESSION_ENDED = "Sua sessão terminou e nada foi salvo. Gere um novo link de acesso na plataforma.";
export const field = (form, name) => form.elements.namedItem(name);
export const formatDate = value => value.slice(0, 10).split("-").reverse().join("/");
export const today = () => new Date().toLocaleDateString("sv-SE");

export function setOptions(select, options) {
	select.replaceChildren(...options.map(([value, label]) => new Option(label, value)));
}

export function element(tag, properties = {}, ...children) {
	const created = Object.assign(document.createElement(tag), properties);
	created.append(...children);
	return created;
}

export async function call(path, method = "GET", body) {
	const options = { method };
	if (body instanceof FormData) options.body = body;
	else if (body) Object.assign(options, { headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
	let response;
	try {
		response = await fetch(`api/${path}`, options);
	} catch {
		throw { detail: "O sistema não respondeu. Confira se ele está rodando." };
	}
	if (response.status === 401) throw { detail: SESSION_ENDED, status: 401 };
	const content = await response.json().catch(() => ({}));
	if (!response.ok) throw { ...content, status: response.status };
	return content;
}

export function notify(text) {
	clearTimeout(toastTimer);
	toast.textContent = text;
	toast.classList.add("visible");
	toastTimer = setTimeout(() => toast.classList.remove("visible"), 6000);
}

export function hideFailure() {
	message.hidden = true;
}

function showFailure(text) {
	toast.classList.remove("visible");
	message.textContent = text;
	message.hidden = false;
	message.scrollIntoView({ block: "center" });
}

export function clearErrors(form) {
	hideFailure();
	form.querySelectorAll("small.error").forEach(hint => hint.remove());
	form.querySelectorAll("[aria-invalid]").forEach(control => {
		control.removeAttribute("aria-invalid");
		control.removeAttribute("aria-describedby");
	});
}

function markError(form, name, text) {
	const found = field(form, name);
	if (!found) return false;
	const control = found instanceof RadioNodeList ? found[0].closest("[role=radiogroup]") : found;
	if (control.closest("[hidden]")) return false;
	if (control.hasAttribute("aria-invalid")) return true;
	const hint = element("small", { className: "error", id: `error-${name}`, textContent: text });
	control.setAttribute("aria-invalid", "true");
	control.setAttribute("aria-describedby", hint.id);
	control.after(hint);
	return true;
}

export function fail(problem, form, fieldByCode = {}) {
	const errors = form ? (problem.errors ?? []).filter(error => markError(form, error.field, error.message)) : [];
	const name = problem.detail?.startsWith("CEP") ? "address.zipCode" : fieldByCode[problem.code];
	if (form && name) markError(form, name, problem.detail);
	const unplaced = (problem.errors ?? []).filter(error => !errors.includes(error)).map(error => `${error.field}: ${error.message}`);
	const text = [errors.length ? "Não foi salvo. Corrija os campos marcados." : "", ...unplaced].filter(Boolean).join(" ");
	showFailure(text || problem.detail || "Não foi possível concluir. Tente de novo.");
	focusError(form);
}

function focusError(form) {
	const invalid = form?.querySelector("[aria-invalid]");
	(invalid?.matches("[role=radiogroup]") ? invalid.querySelector("input") : invalid)?.focus();
}

function convert(control, text) {
	const type = control.dataset.type;
	if (type === "boolean") return text === "true";
	if (type === "percent" || type === "number") return /^\d+([.,]\d+)?$/.test(text) ? Number(text.replace(",", ".")) : NaN;
	return text;
}

function isValid(control, value) {
	if (Number.isNaN(value)) return false;
	if (control.dataset.type === "percent") return value <= 100;
	return control.dataset.type !== "number" || "decimal" in control.dataset || Number.isInteger(value);
}

export function read(form) {
	clearErrors(form);
	const result = {};
	const names = new Set([...form.elements].filter(control => control.name && !control.name.startsWith("_") && !control.matches(":disabled")).map(control => control.name));
	for (const name of names) {
		const found = field(form, name);
		const control = found instanceof RadioNodeList ? found[0] : found;
		if (control.type === "file") continue;
		const text = found.value.trim();
		const value = text ? convert(control, text) : null;
		if (value !== null && !isValid(control, value)) markError(form, name, control.dataset.type === "percent" ? "Use um percentual de 0 a 100, como 1,65." : "Use somente números.");
		const path = name.split(".");
		const last = path.pop();
		path.reduce((parent, key) => parent[key] ??= {}, result)[last] = value;
	}
	[...form.elements].filter(control => control.required && !control.matches(":disabled") && !control.value.trim())
		.forEach(control => markError(form, control.name, control.type === "file" ? "Escolha o arquivo." : "Preencha este campo."));
	form.querySelectorAll("[data-required]").forEach(group => {
		if (!group.closest("[hidden]") && !field(form, group.dataset.required).value) markError(form, group.dataset.required, "Escolha uma opção.");
	});
	if (!form.querySelector("[aria-invalid]")) return result;
	showFailure("Não foi salvo. Corrija os campos marcados.");
	focusError(form);
	return null;
}

export function write(form, values, prefix = "") {
	for (const [key, value] of Object.entries(values ?? {})) {
		const name = prefix + key;
		if (value !== null && typeof value === "object") {
			write(form, value, `${name}.`);
			continue;
		}
		const found = field(form, name);
		if (!found) continue;
		const isNumber = found.dataset?.type === "percent" || found.dataset?.type === "number";
		found.value = isNumber ? String(value ?? "").replace(".", ",") : String(value ?? "");
	}
}

export async function submitting(form, action) {
	const button = form.querySelector("footer [type=submit]");
	button.disabled = true;
	button.setAttribute("aria-busy", "true");
	try {
		await action();
	} finally {
		button.disabled = false;
		button.removeAttribute("aria-busy");
	}
}

export function ask({ title, text, confirm, danger = false, date }) {
	const input = dialog.querySelector("input");
	const button = document.getElementById("dialog-ok");
	dialog.querySelector("h3").textContent = title;
	dialog.querySelector("p").textContent = text;
	button.textContent = confirm;
	button.classList.toggle("danger", danger);
	dialog.querySelector("label").hidden = !date;
	input.required = Boolean(date);
	input.min = date?.minimum ?? "";
	input.value = date?.value ?? "";
	dialog.returnValue = "";
	dialog.showModal();
	return new Promise(resolve => dialog.addEventListener("close", () => resolve(dialog.returnValue === "ok" && (date ? input.value : true)), { once: true }));
}
