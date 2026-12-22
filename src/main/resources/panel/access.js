const token = location.hash.slice(1);
history.replaceState(null, "", location.pathname);

function refuse(title, detail) {
	document.getElementById("title").textContent = title;
	document.getElementById("detail").textContent = detail;
}

async function enter() {
	if (!token) {
		refuse("Acesso restrito", "Esta tela é só para administradores. Gere um link de acesso na plataforma e abra-o aqui.");
		return;
	}
	try {
		const response = await fetch("api/session", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ token }) });
		if (response.ok) {
			location.replace("index.html");
			return;
		}
		refuse("Este link não vale mais", "Cada link abre a tela uma única vez e expira em poucos minutos. Gere um novo na plataforma.");
	} catch {
		refuse("O sistema não respondeu", "Verifique a conexão e abra o link de novo.");
	}
}

enter();
