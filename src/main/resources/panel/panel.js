import { SESSION_ENDED, ask, call, clearErrors, element, fail, field, hideFailure, notify, read, setOptions, submitting, today, write } from "./form.js";
import { closeRule, isEditingRule, showRules, startRules } from "./tax-rules.js";

const DATA_ERRORS = { company_already_exists: "cnpj", cnpj_is_immutable: "cnpj", invalid_cnpj: "cnpj", invalid_state_registration: "stateRegistration",
	invalid_city_code: "address.cityCode", invalid_phone: "address.phone", invalid_ibs_cbs_regime: "ibsCbsRegimeCode" };
const SIMPLES_OPTIONS = [["", "Não optou pelo regime regular"], ["1", "1 - Optou pelo regime regular do IBS e da CBS"]];
const NORMAL_OPTIONS = [["", "Não informar"], ["2", "2 - Opção pendente pelo Simples Nacional, sem regime regular"],
	["3", "3 - Opção pendente pelo Simples com excesso de sublimite, sem regime regular"], ["4", "4 - Opção pendente pelo Simples Nacional, com regime regular"]];
const ENVIRONMENTS = { HOMOLOGATION: "Homologação", PRODUCTION: "Produção" };

const data = document.getElementById("data");
const certificate = document.getElementById("certificate");
const issuance = document.getElementById("issuance");
const application = document.getElementById("application");
const list = document.getElementById("companies");
const more = document.getElementById("more");
const search = document.getElementById("search");
const steps = [...document.querySelectorAll("[data-step]")];
let cities = {};
let company = null;
let listed = [];
let nextPage = 0;
let isDirty = false;

const plural = (count, one, many) => `${count} ${count === 1 ? one : many}`;
const plain = value => value.normalize("NFD").replace(/[^\p{L}\p{N}]/gu, "").toUpperCase();
const maskCnpj = value => value.toUpperCase().replace(/[^0-9A-Z]/g, "").slice(0, 14)
	.replace(/^(.{2})(.)/, "$1.$2").replace(/^(.{6})(.)/, "$1.$2").replace(/^(.{10})(.)/, "$1/$2").replace(/^(.{15})(.)/, "$1-$2");
const maskZip = value => value.replace(/\D/g, "").slice(0, 8).replace(/^(\d{5})(\d)/, "$1-$2");

function showCities(state, selected = "") {
	setOptions(field(data, "address.cityCode"), [["", "Selecione"], ...(cities[state] ?? [])]);
	field(data, "address.cityCode").value = selected ?? "";
	document.getElementById("registration-hint").hidden = state !== "CE";
}

function showIbsOptions(regime, selected = "") {
	const select = field(data, "ibsCbsRegimeCode");
	setOptions(select, regime === "3" ? NORMAL_OPTIONS : regime === "4" ? [["", "MEI não informa IBS nem CBS"]] : SIMPLES_OPTIONS);
	select.disabled = regime === "" || regime === "4";
	select.value = selected ?? "";
}

function fillData() {
	clearErrors(data);
	data.reset();
	const registration = company?.registration ?? { address: { state: "CE" } };
	write(data, registration);
	field(data, "cnpj").value = maskCnpj(registration.cnpj ?? "");
	field(data, "cnpj").readOnly = company !== null;
	field(data, "address.zipCode").value = maskZip(registration.address.zipCode ?? "");
	showCities(registration.address.state, registration.address.cityCode);
	showIbsOptions(field(data, "taxRegimeCode").value, registration.ibsCbsRegimeCode);
	isDirty = false;
}

function showStep(name) {
	document.querySelectorAll(".step").forEach(area => area.hidden = area.id !== name);
	steps.forEach(button => button.setAttribute("aria-current", button.dataset.step === name ? "step" : "false"));
	hideFailure();
}

const currentStep = () => steps.find(button => button.getAttribute("aria-current") === "step")?.dataset.step ?? "data";

async function leaveStep() {
	const isEditing = isDirty || isEditingRule();
	if (isEditing && !await ask({ title: "Sair sem salvar?", text: "O que você digitou nesta etapa será perdido.", confirm: "Sair sem salvar", danger: true })) return false;
	if (isDirty) fillData();
	closeRule();
	return true;
}

function showOverview() {
	const status = company?.status;
	const pill = document.getElementById("company-pill");
	document.getElementById("company-name").textContent = status?.legalName ?? "Nova empresa";
	document.getElementById("company-status").textContent = !status ? "Comece pelos dados. As outras etapas abrem depois de salvar."
		: status.readyToIssue ? `CNPJ ${maskCnpj(status.cnpj)}` : `Para emitir, falta: ${status.pendingItems.join(", ")}.`;
	pill.hidden = !status;
	pill.textContent = status?.readyToIssue ? "Pronta para emitir" : "Incompleta";
	pill.classList.toggle("good", Boolean(status?.readyToIssue));
	const expiration = status?.certificateExpiresAt;
	const missingData = status?.pendingItems.filter(item => !item.startsWith("certificado")).length;
	const linked = company?.applications.filter(item => item.linked && item.active).length;
	const active = company?.rules.filter(rule => !rule.validTo || rule.validTo >= today()).length;
	const summaries = !status ? { data: "Preencher" } : {
		data: missingData ? "Incompletos" : "Completos",
		certificate: !expiration ? "Falta enviar" : new Date(expiration) < new Date() ? "Vencido" : `Até ${new Date(expiration).toLocaleDateString("pt-BR")}`,
		issuance: `${ENVIRONMENTS[status.environment]}, série ${status.defaultSeries}`,
		taxes: active ? plural(active, "regra ativa", "regras ativas") : "Nenhuma regra",
		applications: linked ? plural(linked, "autorizada", "autorizadas") : "Nenhuma autorizada"
	};
	steps.forEach(button => {
		button.disabled = !status && button.dataset.step !== "data";
		button.querySelector("small").textContent = summaries[button.dataset.step] ?? "Depois de salvar";
	});
}

function showCertificate() {
	const current = company.certificate;
	const card = document.getElementById("current-certificate");
	card.hidden = !current;
	document.getElementById("certificate-legend").textContent = current ? "Trocar o certificado A1" : "Enviar certificado A1";
	if (!current) return;
	const isExpired = new Date(current.notAfter) < new Date();
	card.replaceChildren(element("strong", { textContent: isExpired ? "Certificado vencido" : "Certificado em uso" }),
		element("p", { textContent: `CNPJ do titular: ${maskCnpj(current.document)}` }),
		element("p", { textContent: `${isExpired ? "Venceu" : "Vale até"} ${isExpired ? "em " : ""}${new Date(current.notAfter).toLocaleDateString("pt-BR")}` }));
}

async function showNextNumber() {
	const series = field(issuance, "defaultSeries").value.trim();
	const environment = field(issuance, "environment").value;
	const hint = document.getElementById("number-hint");
	hint.textContent = "";
	if (!/^\d{1,3}$/.test(series) || Number(series) > 889) return;
	try {
		const { nextNumber } = await call(`companies/${company.id}/next-number?series=${Number(series)}&environment=${environment}`);
		hint.textContent = `A próxima nota sai com o número ${nextNumber.toLocaleString("pt-BR")}. Mude só se a empresa já emitiu nesta série por outro sistema.`;
	} catch (problem) {
		fail(problem);
	}
}

function applicationItem(item) {
	const button = element("button", { type: "button", className: item.linked ? "ghost" : "", textContent: item.linked ? "Remover acesso" : "Autorizar" });
	button.disabled = !item.active && !item.linked;
	button.addEventListener("click", async () => {
		if (item.linked && !await ask({ title: `Remover o acesso de ${item.name}?`, text: "Esse sistema deixa de emitir e consultar notas desta empresa na hora.", confirm: "Remover acesso", danger: true })) return;
		try {
			await call(`companies/${company.id}/api-clients/${item.id}`, item.linked ? "DELETE" : "PUT");
			notify(item.linked ? "Acesso removido." : "Aplicação autorizada.");
			await reload();
		} catch (problem) {
			fail(problem);
		}
	});
	const state = !item.active ? "Desativada" : item.linked ? "Autorizada" : "Sem acesso";
	return element("li", {}, element("div", {}, element("strong", { textContent: item.name }), element("p", { textContent: `${item.clientId}. ${state}.` })), element("div", { className: "actions" }, button));
}

function showApplications() {
	const area = document.getElementById("application-list");
	area.replaceChildren(...company.applications.map(applicationItem));
	if (!company.applications.length) area.append(element("li", { className: "empty", textContent: "Nenhuma aplicação cadastrada ainda." }));
}

async function load(id) {
	const path = `companies/${id}`;
	const withoutCertificate = problem => {
		if (problem.status !== 404) throw problem;
		return null;
	};
	const [status, registration, current, rules, applications] = await Promise.all([call(`${path}/status`), call(path),
		call(`${path}/certificate`).catch(withoutCertificate), call(`${path}/tax-rules`), call(`${path}/api-clients`)]);
	return { id, status, registration, certificate: current, rules, applications };
}

async function reload() {
	company = await load(company.id);
	showOverview();
	showCertificate();
	showRules(company);
	showApplications();
}

async function openCompany(id, step = "data") {
	try {
		company = await load(id);
		showOverview();
		showCertificate();
		showRules(company);
		showApplications();
		fillData();
		certificate.reset();
		showFile();
		application.reset();
		issuance.reset();
		write(issuance, { environment: company.status.environment, defaultSeries: company.status.defaultSeries });
		showNextNumber();
		showStep(step);
		markCurrent();
	} catch (problem) {
		fail(problem);
	}
}

function openNew() {
	company = null;
	closeRule();
	showOverview();
	fillData();
	showStep("data");
	markCurrent();
	field(data, "cnpj").focus();
}

function markCurrent() {
	list.querySelectorAll("button").forEach(button => button.setAttribute("aria-current", String(button.dataset.id === company?.id)));
}

function companyItem(item) {
	const button = element("button", { type: "button", textContent: item.legalName }, element("span", { textContent: maskCnpj(item.cnpj) }));
	button.dataset.id = item.id;
	button.addEventListener("click", async () => await leaveStep() && openCompany(item.id));
	return element("li", {}, button);
}

function showList() {
	const term = plain(search.value);
	const found = listed.filter(item => plain(`${item.legalName} ${item.cnpj}`).includes(term));
	list.replaceChildren(...found.map(companyItem));
	document.getElementById("search-box").hidden = listed.length < 6;
	if (!found.length) list.append(element("li", { className: "empty", textContent: listed.length ? "Nenhuma empresa com esse nome ou CNPJ." : "Nenhuma empresa ainda." }));
	markCurrent();
}

async function loadCompanies(restart) {
	if (restart) {
		nextPage = 0;
		listed = [];
	}
	const result = await call(`companies?page=${nextPage}`);
	listed.push(...result.content);
	nextPage++;
	more.hidden = nextPage >= (result.totalPages ?? result.page?.totalPages ?? 0);
	showList();
}

async function saveData(event) {
	event.preventDefault();
	const values = read(data);
	if (!values) return;
	values.address.cityName = field(data, "address.cityCode").selectedOptions[0].text;
	const isNew = company === null;
	await submitting(data, async () => {
		try {
			const saved = await call(isNew ? "companies" : `companies/${company.id}`, isNew ? "POST" : "PUT", values);
			isDirty = false;
			await openCompany(saved.id, isNew ? "certificate" : "data");
			notify(isNew ? "Empresa salva. Agora envie o certificado." : "Dados salvos.");
			await loadCompanies(true);
		} catch (problem) {
			fail(problem, data, DATA_ERRORS);
		}
	});
}

function showFile() {
	const file = field(certificate, "file").files[0];
	document.getElementById("file-name").textContent = file?.name ?? "Escolher arquivo .pfx ou .p12";
	document.getElementById("drop").classList.toggle("chosen", Boolean(file));
}

async function saveCertificate(event) {
	event.preventDefault();
	if (!read(certificate)) return;
	const file = field(certificate, "file").files[0];
	if (file.size > 50 * 1024) {
		fail({ detail: "O arquivo do certificado deve ter até 50 KB." });
		return;
	}
	const isFirst = !company.certificate;
	await submitting(certificate, async () => {
		try {
			const body = new FormData();
			body.append("file", file);
			body.append("password", field(certificate, "password").value);
			await call(`companies/${company.id}/certificate`, "PUT", body);
			certificate.reset();
			showFile();
			await reload();
			if (isFirst) showStep("issuance");
			notify(isFirst ? "Certificado salvo. Agora confira o ambiente e a série." : "Certificado trocado.");
		} catch (problem) {
			fail(problem, certificate);
		}
	});
}

async function saveIssuance(event) {
	event.preventDefault();
	const values = read(issuance);
	if (!values) return;
	const goesLive = values.environment === "PRODUCTION" && company.status.environment !== "PRODUCTION";
	if (goesLive && !await ask({ title: "Passar para produção?", text: `As próximas notas de ${company.status.legalName} terão valor fiscal e geram imposto de verdade.`, confirm: "Passar para produção", danger: true })) return;
	await submitting(issuance, async () => {
		try {
			await call(`companies/${company.id}/nfe-settings`, "PUT", values);
			field(issuance, "nextNumber").value = "";
			await reload();
			await showNextNumber();
			notify("Emissão salva.");
		} catch (problem) {
			fail(problem, issuance, { number_already_used: "nextNumber" });
		}
	});
}

async function saveApplication(event) {
	event.preventDefault();
	const values = read(application);
	if (!values) return;
	await submitting(application, async () => {
		try {
			await call(`companies/${company.id}/api-clients`, "POST", values);
			application.reset();
			await reload();
			notify("Aplicação cadastrada e autorizada.");
		} catch (problem) {
			fail(problem.status === 409 ? { detail: "Já existe uma aplicação com este Client ID. Procure na lista acima e clique em Autorizar." } : problem, application);
		}
	});
}

async function showSession() {
	const session = await call("session");
	const end = new Date(session.expiresAt);
	document.getElementById("person").textContent = `${session.name}, sessão até ${end.toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" })}`;
	const remaining = end - Date.now();
	setTimeout(() => notify("Sua sessão termina em 5 minutos. Salve o que estiver fazendo."), Math.max(remaining - 300000, 0));
	setTimeout(() => fail({ detail: SESSION_ENDED }), Math.max(remaining, 0));
}

async function leave() {
	if (!await leaveStep()) return;
	try {
		await call("session", "DELETE");
	} catch (problem) {
		if (problem.status !== 401) {
			fail({ detail: "Não foi possível sair. Tente de novo." });
			return;
		}
	}
	location.replace("acesso.html");
}

function startCertificate() {
	const drop = document.getElementById("drop");
	const reveal = document.getElementById("reveal");
	field(certificate, "file").addEventListener("change", showFile);
	["dragover", "dragleave", "drop"].forEach(type => drop.addEventListener(type, event => {
		event.preventDefault();
		drop.classList.toggle("over", type === "dragover");
	}));
	drop.addEventListener("drop", event => {
		field(certificate, "file").files = event.dataTransfer.files;
		showFile();
	});
	reveal.addEventListener("click", () => {
		const password = field(certificate, "password");
		const isVisible = password.type === "text";
		password.type = isVisible ? "password" : "text";
		reveal.textContent = isVisible ? "Mostrar senha" : "Esconder senha";
		reveal.setAttribute("aria-pressed", String(!isVisible));
	});
}

async function start() {
	cities = await (await fetch("cities.json")).json();
	setOptions(field(data, "address.state"), Object.keys(cities).map(state => [state, state]));
	data.addEventListener("input", event => {
		isDirty = true;
		if (event.target.name === "cnpj") event.target.value = maskCnpj(event.target.value);
		if (event.target.name === "address.zipCode") event.target.value = maskZip(event.target.value);
	});
	data.addEventListener("change", event => {
		if (event.target.name === "address.state") showCities(event.target.value);
		if (event.target.name === "taxRegimeCode") showIbsOptions(event.target.value);
	});
	data.addEventListener("submit", saveData);
	document.getElementById("discard").addEventListener("click", fillData);
	startCertificate();
	certificate.addEventListener("submit", saveCertificate);
	issuance.addEventListener("submit", saveIssuance);
	issuance.addEventListener("change", event => event.target.name !== "nextNumber" && showNextNumber());
	application.addEventListener("submit", saveApplication);
	startRules(reload);
	steps.forEach(button => button.addEventListener("click", async () => button.dataset.step !== currentStep() && await leaveStep() && showStep(button.dataset.step)));
	document.getElementById("new-company").addEventListener("click", async () => await leaveStep() && openNew());
	more.addEventListener("click", () => loadCompanies(false).catch(problem => fail(problem)));
	search.addEventListener("input", showList);
	document.getElementById("leave").addEventListener("click", leave);
	addEventListener("beforeunload", event => (isDirty || isEditingRule()) && event.preventDefault());
	openNew();
	await showSession();
	await loadCompanies(true);
}

start().catch(problem => fail(problem));
