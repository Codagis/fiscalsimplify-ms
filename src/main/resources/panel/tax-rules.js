import { ask, call, clearErrors, element, fail, field, formatDate, notify, read, setOptions, submitting, today, write } from "./form.js";

const ORIGINS = [["", "Selecione"], ["0", "0 - Nacional, exceto as dos códigos 3, 4, 5 e 8"], ["1", "1 - Estrangeira, importação direta"],
	["2", "2 - Estrangeira, comprada no mercado interno"], ["3", "3 - Nacional, conteúdo de importação acima de 40% e até 70%"],
	["4", "4 - Nacional, processos produtivos básicos"], ["5", "5 - Nacional, conteúdo de importação até 40%"],
	["6", "6 - Estrangeira, importação direta, sem similar nacional, lista CAMEX"], ["7", "7 - Estrangeira, mercado interno, sem similar nacional, lista CAMEX"],
	["8", "8 - Nacional, conteúdo de importação acima de 70%"]];
const BASE_MODES = [["", "Selecione"], ["0", "0 - Margem de valor agregado (%)"], ["1", "1 - Pauta (valor)"], ["2", "2 - Preço tabelado máximo (valor)"], ["3", "3 - Valor da operação"]];
const SUBSTITUTION_MODES = [["", "Selecione"], ["0", "0 - Preço tabelado ou máximo sugerido"], ["1", "1 - Lista negativa (valor)"], ["2", "2 - Lista positiva (valor)"],
	["3", "3 - Lista neutra (valor)"], ["4", "4 - Margem de valor agregado (%)"], ["5", "5 - Pauta (valor)"], ["6", "6 - Valor da operação"]];
const ACTIVITIES = [["", "Não informar"], ["01", "01 - Revenda ou venda de mercadoria industrializada pelo contribuinte, Anexo I"],
	["02", "02 - Demais bens materiais, sem ICMS, Anexo I"], ["03", "03 - Venda de mercadoria industrializada, Zona Franca de Manaus, Anexo II"],
	["04", "04 - Demais bens materiais, Zona Franca de Manaus, sem ICMS, Anexo II"], ["90", "90 - Operações não tributáveis"]];
const NORMAL_CODES = [["00", "Tributada integralmente", "rate fund"], ["10", "Tributada com substituição tributária", "rate fund substitution"],
	["20", "Com redução de base", "rate reduction fund"], ["30", "Isenta com substituição tributária", "substitution"], ["40", "Isenta", ""], ["41", "Não tributada", ""],
	["50", "Suspensa", ""], ["51", "Diferimento", "rate reduction deferral"], ["60", "ICMS já recolhido por substituição", ""],
	["70", "Redução de base com substituição tributária", "rate reduction fund substitution"], ["90", "Outras", "rate reduction fund open"]];
const SIMPLES_CODES = [["101", "Com crédito", "credit"], ["102", "Sem crédito", ""], ["103", "Isenção por faixa de receita bruta", ""],
	["201", "Com crédito e substituição tributária", "credit substitution"], ["202", "Sem crédito e com substituição tributária", "substitution"],
	["203", "Isenção por faixa de receita bruta, com substituição tributária", "substitution"], ["300", "Imune", ""], ["400", "Não tributada", ""],
	["500", "ICMS já recolhido por substituição", ""], ["900", "Outras", "rate reduction credit open"]];
const REQUIRED_BY_CODE = { "00": "rate", 10: "rate", 20: "rate reduction", 51: "rate deferral", 70: "rate reduction", 101: "credit", 201: "credit" };
const RECIPIENTS = { TAXPAYER: "contribuinte", EXEMPT: "contribuinte isento de inscrição", NON_TAXPAYER: "não contribuinte" };

const form = document.getElementById("rule");
const list = document.getElementById("rule-list");
const listArea = document.getElementById("rules");
let company;
let onChange;

const usesSimplesCodes = () => ["SIMPLES_NACIONAL", "MEI"].includes(company.status.taxRegime);
const codes = () => usesSimplesCodes() ? SIMPLES_CODES : NORMAL_CODES;

function refresh() {
	const value = name => field(form, name).value;
	const checked = name => field(form, name).checked;
	const regime = company.status.taxRegime;
	const code = value("definition.icms.code");
	const shows = new Set((codes().find(([known]) => known === code)?.[2] ?? "").split(" "));
	const isInterstate = value("operationScope") === "INTERSTATE";
	const isSimples = regime === "SIMPLES_NACIONAL";
	const hasSubstitution = shows.has("substitution") || shows.has("open") && checked("_substitution");
	const visible = {
		ncm: value("_target") === "ncm", product: value("_target") === "product", interstate: isInterstate,
		rate: shows.has("rate"), reduction: shows.has("reduction"), deferral: shows.has("deferral"), credit: shows.has("credit"), fund: shows.has("fund"),
		open: shows.has("open"), substitution: hasSubstitution,
		destination: isInterstate && value("recipientType") === "NON_TAXPAYER" && !usesSimplesCodes() && shows.has("rate") && !(shows.has("open") && !value("definition.icms.rate")),
		contributions: value("validFrom") < "2027", ibs: regime !== "MEI", "ibs-choice": regime !== "NORMAL", "ibs-fields": regime === "NORMAL" || checked("_ibsCbs"),
		"ibs-regular": !isSimples || company.registration.ibsCbsRegimeCode === "1", "ibs-simples": isSimples || regime === "SIMPLES_EXCESS",
		ipi: checked("_ipi"), "simples-activity": isSimples || regime === "SIMPLES_EXCESS"
	};
	form.querySelectorAll("[data-when]").forEach(area => area.hidden = !visible[area.dataset.when]);
	form.querySelectorAll("input, select, textarea").forEach(control => {
		const hiddenArea = control.closest("[data-when][hidden]");
		control.disabled = Boolean(hiddenArea);
	});
	const required = new Set((REQUIRED_BY_CODE[code] ?? "").split(" "));
	field(form, "definition.icms.rate").required = required.has("rate");
	field(form, "definition.icms.baseMode").required = required.has("rate") || Boolean(value("definition.icms.rate"));
	field(form, "definition.icms.baseReduction").required = required.has("reduction");
	field(form, "definition.icms.deferralRate").required = required.has("deferral");
	field(form, "definition.icms.simplesCreditRate").required = required.has("credit");
	field(form, "definition.cest").required = hasSubstitution;
	document.getElementById("cest-optional").hidden = hasSubstitution;
}

function openRule(rule) {
	form.reset();
	clearErrors(form);
	const states = [...document.querySelector("#data [name='address.state']").options].map(option => option.value).filter(state => state !== company.status.state);
	setOptions(field(form, "destinationState"), [["", "Qualquer outra UF"], ...states.map(state => [state, state])]);
	setOptions(field(form, "definition.icms.code"), [["", "Selecione"], ...codes().map(([code, label]) => [code, `${code} - ${label}`])]);
	document.getElementById("icms-label").textContent = usesSimplesCodes() ? "CSOSN do ICMS" : "CST do ICMS";
	field(form, "validFrom").value = today();
	if (rule) {
		write(form, { ...rule, validFrom: today(), validTo: null });
		field(form, "_target").value = rule.ncm ? "ncm" : "product";
		field(form, "_substitution").checked = Boolean(rule.definition.substitution);
		field(form, "_ipi").checked = Boolean(rule.definition.ipi);
		field(form, "_ibsCbs").checked = Boolean(rule.definition.ibsCbs);
	}
	refresh();
	showForm(true);
	form.scrollIntoView({ block: "start" });
	field(form, rule?.productCode ? "productCode" : "ncm").focus({ preventScroll: true });
}

function showForm(visible) {
	form.hidden = !visible;
	listArea.hidden = visible;
}

export const isEditingRule = () => !form.hidden;

export function closeRule() {
	showForm(false);
}

function describe(rule) {
	const place = rule.operationScope === "INTRASTATE" ? "Mesmo estado" : rule.destinationState ? `Venda para ${rule.destinationState}` : "Outro estado";
	const validity = rule.validTo ? `de ${formatDate(rule.validFrom)} até ${formatDate(rule.validTo)}` : `desde ${formatDate(rule.validFrom)}`;
	return `${place}, ${RECIPIENTS[rule.recipientType]}, ${validity}`;
}

function ruleItem(rule) {
	const isEnded = Boolean(rule.validTo) && rule.validTo < today();
	const rate = rule.definition.icms.rate;
	const summary = `CFOP ${rule.definition.cfop}, ICMS ${rule.definition.icms.code}${rate == null ? "" : ` a ${String(rate).replace(".", ",")}%`}`;
	const copy = element("button", { type: "button", className: "ghost", textContent: "Duplicar" });
	copy.addEventListener("click", () => openRule(rule));
	const actions = element("div", { className: "actions" }, copy);
	if (!rule.validTo) {
		const close = element("button", { type: "button", className: "ghost", textContent: "Encerrar" });
		close.addEventListener("click", () => endRule(rule));
		actions.append(close);
	}
	const text = element("div", {}, element("strong", { textContent: rule.ncm ? `NCM ${rule.ncm}` : `Produto ${rule.productCode}` }),
		element("p", { textContent: describe(rule) }), element("p", { textContent: summary }), ...rule.warnings.map(warning => element("p", { className: "warning", textContent: warning })));
	return element("li", { className: isEnded ? "ended" : "" }, text, actions);
}

async function endRule(rule) {
	const lastDay = await ask({ title: "Encerrar esta regra?", text: "Ela deixa de valer depois do dia escolhido e não pode ser reaberta. Notas já emitidas não mudam.", confirm: "Encerrar regra",
		date: { minimum: rule.validFrom, value: rule.validFrom > today() ? rule.validFrom : today() } });
	if (!lastDay) return;
	try {
		await call(`companies/${company.id}/tax-rules/${rule.id}/closing`, "POST", { lastDay });
		notify("Regra encerrada.");
		await onChange();
	} catch (problem) {
		fail(problem);
	}
}

export function showRules(current) {
	company = current;
	list.replaceChildren(...company.rules.map(ruleItem));
	if (!company.rules.length) list.append(element("li", { className: "empty", textContent: "Nenhuma regra ainda." }));
}

async function saveRule(event) {
	event.preventDefault();
	field(form, "ncm").value = field(form, "ncm").value.replace(/\D/g, "");
	field(form, "definition.cest").value = field(form, "definition.cest").value.replace(/\D/g, "");
	const values = read(form);
	if (!values) return;
	await submitting(form, async () => {
		try {
			const saved = await call(`companies/${company.id}/tax-rules`, "POST", values);
			showForm(false);
			notify(saved.warnings.length ? "Regra salva, com um aviso para conferir." : "Regra salva.");
			await onChange();
		} catch (problem) {
			fail(problem, form, { invalid_ncm: "ncm", invalid_cfop: "definition.cfop", unsupported_icms_code: "definition.icms.code", tax_rule_overlap: "validFrom",
				invalid_validity: "validTo", invalid_interstate_rate: "definition.icms.rate", invalid_destination_state: "destinationState" });
		}
	});
}

export function startRules(changed) {
	onChange = changed;
	setOptions(field(form, "definition.origin"), ORIGINS);
	setOptions(field(form, "definition.icms.baseMode"), BASE_MODES);
	setOptions(field(form, "definition.substitution.baseMode"), SUBSTITUTION_MODES);
	setOptions(field(form, "definition.simplesActivityCode"), ACTIVITIES);
	document.getElementById("new-rule").addEventListener("click", () => openRule(null));
	document.getElementById("cancel-rule").addEventListener("click", () => { clearErrors(form); showForm(false); });
	form.addEventListener("change", refresh);
	form.addEventListener("submit", saveRule);
}
