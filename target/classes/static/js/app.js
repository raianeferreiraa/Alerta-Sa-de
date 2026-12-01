/* =========================================================
   Alerta Saúde — front-end (JavaScript puro, sem dependências)
   ========================================================= */
(() => {
  'use strict';

  // ------------------------------------------------------------------
  // Utilidades
  // ------------------------------------------------------------------
  const $ = (seletor) => document.querySelector(seletor);

  const PRIORIDADE = { BAIXA: 'Baixa', MEDIA: 'Média', ALTA: 'Alta', URGENTE: 'Urgente' };
  const STATUS = { PENDENTE: 'Pendente', RESOLVIDO: 'Resolvido' };
  const PERFIL = {
    ROLE_ACS: 'ACS',
    ROLE_VIGILANCIA: 'Vigilância Sanitária',
    ROLE_ADMIN: 'Administrador'
  };
  const CHAVE_SESSAO = 'alertasaude.token';

  function h(tag, props = {}, ...filhos) {
    const el = document.createElement(tag);
    for (const [chave, valor] of Object.entries(props)) {
      if (valor === null || valor === undefined || valor === false) continue;
      if (chave === 'class') el.className = valor;
      else if (chave.startsWith('on')) el.addEventListener(chave.slice(2), valor);
      else el.setAttribute(chave, valor);
    }
    for (const filho of filhos.flat()) {
      if (filho === null || filho === undefined || filho === false) continue;
      el.append(filho instanceof Node ? filho : document.createTextNode(String(filho)));
    }
    return el;
  }

  function formatarData(iso) {
    if (!iso) return '';
    const d = new Date(iso);
    return Number.isNaN(d.getTime())
      ? iso
      : d.toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
  }

  function urlSegura(texto) {
    try {
      const u = new URL(texto);
      return u.protocol === 'http:' || u.protocol === 'https:' ? u.href : null;
    } catch {
      return null;
    }
  }

  function tokenBasic(email, senha) {
    const bytes = new TextEncoder().encode(`${email}:${senha}`);
    let binario = '';
    bytes.forEach((b) => { binario += String.fromCharCode(b); });
    return btoa(binario);
  }

  let timerToast;
  function toast(mensagem, tipo = '') {
    const el = $('#toast');
    if (!el) return;
    el.textContent = mensagem;
    el.className = 'toast' + (tipo ? ' ' + tipo : '');
    el.hidden = false;
    clearTimeout(timerToast);
    timerToast = setTimeout(() => { el.hidden = true; }, 4000);
  }

  function lerSessao() {
    try { return sessionStorage.getItem(CHAVE_SESSAO); } catch { return null; }
  }
  function gravarSessao(token) {
    try {
      if (token) sessionStorage.setItem(CHAVE_SESSAO, token);
      else sessionStorage.removeItem(CHAVE_SESSAO);
    } catch { /* ignorar */ }
  }

  // ------------------------------------------------------------------
  // Cliente da API
  // ------------------------------------------------------------------
  class ApiError extends Error {
    constructor(status, corpo) {
      super((corpo && corpo.mensagem) || `Erro inesperado (${status}).`);
      this.status = status;
      this.campos = (corpo && corpo.campos) || [];
    }
  }

  let sessao = null;

  async function api(caminho, { method = 'GET', body, token, isFormData = false } = {}) {
    const headers = { Accept: 'application/json', 'X-Requested-With': 'XMLHttpRequest' };
    const credencial = token || (sessao && sessao.token);
    if (credencial) headers.Authorization = 'Basic ' + credencial;
    
    if (body !== undefined && !isFormData) {
      headers['Content-Type'] = 'application/json';
    }

    let resposta;
    try {
      resposta = await fetch(caminho, {
        method,
        headers,
        body: body !== undefined ? (isFormData ? body : JSON.stringify(body)) : undefined
      });
    } catch {
      throw new ApiError(0, { mensagem: 'Não foi possível contatar o servidor.' });
    }

    let dados = null;
    const texto = await resposta.text();
    if (texto) {
      try { dados = JSON.parse(texto); } catch { /* corpo não-JSON */ }
    }

    if (!resposta.ok) {
      if (resposta.status === 401 && sessao) sair('Sessão expirada. Entre novamente.');
      throw new ApiError(resposta.status, dados);
    }
    return dados;
  }

  const temPerfil = (p) => !!sessao && sessao.user.perfis.includes(p);
  const ehAcs = () => temPerfil('ROLE_ACS');
  const veRelatorio = () => temPerfil('ROLE_VIGILANCIA') || temPerfil('ROLE_ADMIN');
  const podeResolver = () => temPerfil('ROLE_VIGILANCIA');
  const podeCadastrarAcs = () => temPerfil('ROLE_VIGILANCIA') || temPerfil('ROLE_ADMIN');

  // ------------------------------------------------------------------
  // Login / logout
  // ------------------------------------------------------------------
  function mostrarErroLogin(mensagem) {
    const el = $('#loginErro');
    if (!el) return;
    el.textContent = mensagem || '';
    el.hidden = !mensagem;
  }

  async function entrar(evento) {
    evento.preventDefault();
    const email = $('#loginEmail').value.trim();
    const senha = $('#loginSenha').value;
    if (!email || !senha) {
      mostrarErroLogin('Informe e-mail e senha.');
      return;
    }

    const botao = $('#btnLogin');
    if (botao) botao.disabled = true;
    mostrarErroLogin('');
    try {
      const token = tokenBasic(email, senha);
      const user = await api('/api/me', { token });
      sessao = { token, user };
      gravarSessao(token);
      $('#loginSenha').value = '';
      montarInterface();
    } catch (e) {
      mostrarErroLogin(e.status === 401 ? 'E-mail ou senha incorretos.' : e.message);
    } finally {
      if (botao) botao.disabled = false;
    }
  }

  function sair(mensagem) {
    sessao = null;
    gravarSessao(null);
    $('#topbar').hidden = true;
    for (const id of ['#viewAcs', '#viewPainel', '#viewUsuarios']) {
      const el = $(id);
      if (el) el.hidden = true;
    }
    $('#viewLogin').hidden = false;
    mostrarErroLogin(mensagem || '');
    $('#loginEmail').focus();
  }

  // ------------------------------------------------------------------
  // Montagem da interface conforme o perfil
  // ------------------------------------------------------------------
  function montarInterface() {
    const { user } = sessao;
    $('#viewLogin').hidden = true;
    $('#topbar').hidden = false;
    $('#userName').textContent = user.nome;
    $('#userRole').textContent = user.perfis.map((p) => PERFIL[p] || p).join(', ');

    const abas = [];
    if (ehAcs()) abas.push({ id: 'acs', rotulo: 'Registrar ocorrência' });
    if (veRelatorio()) abas.push({ id: 'painel', rotulo: 'Painel de ocorrências' });
    if (podeCadastrarAcs()) abas.push({ id: 'usuarios', rotulo: 'Cadastrar ACS' });

    const nav = $('#tabs');
    nav.replaceChildren(...abas.map((aba) =>
      h('button', { class: 'tab', type: 'button', 'data-aba': aba.id, onclick: () => abrirAba(aba.id) }, aba.rotulo)));
    nav.hidden = abas.length < 2;

    if (abas.length === 0) {
      toast('Seu usuário não tem um perfil com acesso às telas.', 'erro');
      return;
    }
    abrirAba(abas[0].id);
  }

  function abrirAba(id) {
    const viewAcs = $('#viewAcs');
    const viewPainel = $('#viewPainel');
    const viewUsuarios = $('#viewUsuarios');

    if (viewAcs) viewAcs.hidden = id !== 'acs';
    if (viewPainel) viewPainel.hidden = id !== 'painel';
    if (viewUsuarios) viewUsuarios.hidden = id !== 'usuarios';

    document.querySelectorAll('.tab').forEach((b) => {
      if (b.dataset.aba === id) b.setAttribute('aria-current', 'page');
      else b.removeAttribute('aria-current');
    });

    if (id === 'acs') {
      carregarCategorias();
      carregarMinhas();
    } else if (id === 'painel') {
      carregarPainel();
    } else if (id === 'usuarios') {
      const campoNome = $('#cadAcsNome');
      if (campoNome) campoNome.focus();
    }
  }

  // ------------------------------------------------------------------
  // Cadastro de ACS (Vigilância / Admin)
  // ------------------------------------------------------------------
  async function cadastrarAcs(evento) {
    evento.preventDefault();

    const nome = ($('#cadAcsNome')?.value || '').trim();
    const email = ($('#cadAcsEmail')?.value || '').trim();
    const senha = $('#cadAcsSenha')?.value || '';
    const botao = $('#btnCadastrarAcs');

    if (!nome || !email || senha.length < 6) {
      toast('Preencha nome, e-mail válido e senha com no mínimo 6 caracteres.', 'erro');
      return;
    }

    if (botao) botao.disabled = true;
    try {
      const criado = await api('/api/usuarios/acs', {
        method: 'POST',
        body: { nome, email, senha }
      });

      toast(`ACS "${criado.nome}" cadastrado com sucesso!`);
      const form = $('#formCadastrarAcs');
      if (form) form.reset();
      const campoNome = $('#cadAcsNome');
      if (campoNome) campoNome.focus();
    } catch (e) {
      const detalheCampo = e.campos && e.campos.length ? ` (${e.campos[0].mensagem})` : '';
      toast((e.message || 'Não foi possível cadastrar o ACS.') + detalheCampo, 'erro');
    } finally {
      if (botao) botao.disabled = false;
    }
  }

  // ------------------------------------------------------------------
  // Componentes: cartão de ocorrência e paginação
  // ------------------------------------------------------------------
  function cartaoOcorrencia(o, { comAcao }) {
    const resolvida = o.status === 'RESOLVIDO';

    const meta = h('p', { class: 'oc-meta' }, h('span', {}, o.endereco));
    if (o.latitude != null && o.longitude != null) {
      meta.append(h('a', {
        href: `https://www.openstreetmap.org/?mlat=${o.latitude}&mlon=${o.longitude}#map=18/${o.latitude}/${o.longitude}`,
        target: '_blank', rel: 'noopener noreferrer'
      }, 'Ver no mapa'));
    }
    meta.append(h('span', {}, 'Registrada por ' + o.registradoPor));

    const fotos = (o.fotos || []).map((url, i) => {
      const segura = urlSegura(url);
      const rotulo = 'Foto ' + (i + 1);
      return segura
        ? h('a', { href: segura, target: '_blank', rel: 'noopener noreferrer' }, rotulo)
        : h('span', { title: 'Link inválido' }, rotulo + ' (link inválido)');
    });

    const rodape = h('div', { class: 'oc-foot' });
    if (resolvida) {
      rodape.append(h('span', { class: 'muted' },
        `Resolvida por ${o.resolvidoPor || '—'} em ${formatarData(o.dataResolucao)}`));
    } else {
      rodape.append(h('span', { class: 'muted' }, 'Aguardando a Vigilância Sanitária'));
      if (comAcao === 'vigilancia' && podeResolver()) {
        const botao = h('button', { class: 'btn ok', type: 'button' }, 'Marcar como resolvida');
        botao.addEventListener('click', () => resolverOcorrencia(o.id, botao));
        rodape.append(botao);
      } else if (comAcao === 'acs' && ehAcs()) {
        const btnEditar = h('button', {
          class: 'btn ghost',
          type: 'button',
          onclick: () => abrirEdicaoOcorrencia(o)
        }, 'Editar');

        const btnExcluir = h('button', {
          class: 'btn danger',
          type: 'button',
          onclick: () => excluirOcorrencia(o.id, btnExcluir)
        }, 'Excluir');

        rodape.append(btnEditar, btnExcluir);
      }
    }

    return h('article', { class: `oc ${o.prioridade} ${o.status}` },
      h('div', { class: 'oc-head' },
        h('span', { class: 'oc-id' }, '#' + o.id),
        h('span', { class: 'badge ' + o.prioridade }, PRIORIDADE[o.prioridade] || o.prioridade),
        h('span', { class: 'badge ' + o.status }, STATUS[o.status] || o.status),
        h('span', { class: 'oc-date' }, formatarData(o.dataRegistro))),
      h('h3', {}, o.categoria),
      h('p', { class: 'oc-desc' }, o.descricao),
      meta,
      fotos.length ? h('div', { class: 'oc-fotos' }, fotos) : null,
      rodape);
  }

  function renderizarLista(container, pagina, opcoes) {
    if (!pagina.conteudo.length) {
      container.replaceChildren(h('div', { class: 'vazio' }, 'Nenhuma ocorrência encontrada.'));
      return;
    }
    container.replaceChildren(...pagina.conteudo.map((o) => cartaoOcorrencia(o, opcoes)));
  }

  function renderizarPaginacao(container, pagina, aoMudar) {
    container.replaceChildren();
    if (pagina.totalPaginas <= 1) return;
    container.append(
      h('button', { class: 'btn ghost', type: 'button', disabled: pagina.pagina === 0,
        onclick: () => aoMudar(pagina.pagina - 1) }, 'Anterior'),
      h('span', { class: 'muted' }, `Página ${pagina.pagina + 1} de ${pagina.totalPaginas}`),
      h('button', { class: 'btn ghost', type: 'button',
        disabled: pagina.pagina >= pagina.totalPaginas - 1,
        onclick: () => aoMudar(pagina.pagina + 1) }, 'Próxima'));
  }

  const aCarregar = () => h('p', { class: 'muted' }, 'Carregando…');
  const mensagemErro = (e) => h('p', { class: 'alert erro' }, e.message);

  // ------------------------------------------------------------------
  // Tela do ACS
  // ------------------------------------------------------------------
  const estadoMinhas = { pagina: 0 };
  let categoriasCache = [];

  async function carregarCategorias() {
    const select = $('#fCategoria');
    if (!select) return;
    if (!categoriasCache.length) {
      try {
        categoriasCache = await api('/api/categorias');
      } catch (e) {
        toast('Não foi possível carregar as categorias: ' + e.message, 'erro');
        return;
      }
    }
    if (!select.options.length) {
      select.replaceChildren(...categoriasCache.map((c) =>
        h('option', { value: c.id, title: c.descricao || '' }, c.nome)));
    }
  }

  async function carregarMinhas() {
    const caixa = $('#minhasLista');
    if (!caixa) return;
    caixa.replaceChildren(aCarregar());
    try {
      const pagina = await api(`/api/ocorrencias/minhas?page=${estadoMinhas.pagina}&size=5`);
      renderizarLista(caixa, pagina, { comAcao: 'acs' });
      renderizarPaginacao($('#minhasPager'), pagina, (n) => { estadoMinhas.pagina = n; carregarMinhas(); });
    } catch (e) {
      caixa.replaceChildren(mensagemErro(e));
    }
  }

  function mostrarErrosFormulario(erro) {
    const caixa = $('#formErro');
    if (!caixa) return;
    if (!erro) { caixa.hidden = true; caixa.replaceChildren(); return; }
    caixa.replaceChildren(erro.message);
    if (erro.campos && erro.campos.length) {
      caixa.append(h('ul', {}, erro.campos.map((c) => h('li', {}, c.mensagem))));
    }
    caixa.hidden = false;
  }

  function numeroOuNulo(valor) {
    const t = String(valor).trim().replace(',', '.');
    if (t === '') return null;
    const n = Number(t);
    return Number.isFinite(n) ? n : null;
  }

  async function registrarOcorrencia(evento) {
    evento.preventDefault();
    mostrarErrosFormulario(null);

    const formData = new FormData();
    formData.append('descricao', $('#fDescricao').value.trim());
    formData.append('endereco', $('#fEndereco').value.trim());
    
    const lat = numeroOuNulo($('#fLat').value);
    const lng = numeroOuNulo($('#fLng').value);
    if (lat !== null) formData.append('latitude', lat);
    if (lng !== null) formData.append('longitude', lng);
    
    formData.append('prioridade', $('#fPrioridade').value);
    formData.append('categoriaId', Number($('#fCategoria').value) || '');

    const inputFile = $('#fFotos');
    if (inputFile && inputFile.files[0]) {
      formData.append('fotoFile', inputFile.files[0]);
    }

    const botao = $('#btnEnviar');
    if (botao) botao.disabled = true;
    try {
      const criada = await api('/api/ocorrencias', { method: 'POST', body: formData, isFormData: true });
      toast(`Ocorrência #${criada.id} registrada com sucesso.`);
      $('#formOcorrencia').reset();
      estadoMinhas.pagina = 0;
      carregarMinhas();
    } catch (e) {
      mostrarErrosFormulario(e);
    } finally {
      if (botao) botao.disabled = false;
    }
  }

  async function popularSelectCategorias(seletor, valorSelecionado) {
    const select = $(seletor);
    if (!select) return;
    if (!categoriasCache.length) {
      categoriasCache = await api('/api/categorias');
    }
    select.replaceChildren(...categoriasCache.map((c) =>
      h('option', { value: c.id, title: c.descricao || '' }, c.nome)));
    if (valorSelecionado != null) {
      for (const opt of select.options) {
        if (opt.textContent === valorSelecionado || String(opt.value) === String(valorSelecionado)) {
          select.value = opt.value;
          break;
        }
      }
    }
  }

  async function abrirEdicaoOcorrencia(o) {
    const box = $('#edicaoOcorrenciaBox');
    if (!box) return;

    try {
      await popularSelectCategorias('#editCategoria', o.categoria);
    } catch (e) {
      toast('Não foi possível carregar as categorias: ' + e.message, 'erro');
    }

    $('#editOcId').value = o.id;
    $('#editOcIdLabel').textContent = '#' + o.id;
    $('#editPrioridade').value = o.prioridade;
    $('#editDescricao').value = o.descricao || '';
    $('#editEndereco').value = o.endereco || '';
    $('#editLat').value = o.latitude != null ? o.latitude : '';
    $('#editLng').value = o.longitude != null ? o.longitude : '';
    const editFoto = $('#editFoto');
    if (editFoto) editFoto.value = '';

    box.hidden = false;
    box.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }

  function fecharEdicaoOcorrencia() {
    const box = $('#edicaoOcorrenciaBox');
    if (box) box.hidden = true;
    const form = $('#formEditarOcorrencia');
    if (form) form.reset();
  }

  async function salvarEdicaoOcorrencia(evento) {
    evento.preventDefault();
    const id = $('#editOcId')?.value;
    if (!id) return;

    const formData = new FormData();
    formData.append('descricao', ($('#editDescricao')?.value || '').trim());
    formData.append('endereco', ($('#editEndereco')?.value || '').trim());

    const lat = numeroOuNulo($('#editLat')?.value ?? '');
    const lng = numeroOuNulo($('#editLng')?.value ?? '');
    if (lat !== null) formData.append('latitude', lat);
    if (lng !== null) formData.append('longitude', lng);

    formData.append('prioridade', $('#editPrioridade')?.value || '');
    formData.append('categoriaId', Number($('#editCategoria')?.value) || '');

    const inputFoto = $('#editFoto');
    if (inputFoto && inputFoto.files[0]) {
      formData.append('fotoFile', inputFoto.files[0]);
    }

    const botao = $('#btnSalvarEdicao');
    if (botao) botao.disabled = true;
    try {
      await api(`/api/ocorrencias/${id}`, {
        method: 'PUT',
        body: formData,
        isFormData: true
      });
      toast(`Ocorrência #${id} atualizada com sucesso.`);
      fecharEdicaoOcorrencia();
      carregarMinhas();
    } catch (e) {
      toast(e.message || 'Não foi possível atualizar a ocorrência.', 'erro');
    } finally {
      if (botao) botao.disabled = false;
    }
  }

  async function excluirOcorrencia(id, botao) {
    if (!confirm(`Deseja realmente excluir a ocorrência #${id}?`)) return;
    if (botao) botao.disabled = true;
    try {
      await api(`/api/ocorrencias/${id}`, { method: 'DELETE' });
      toast(`Ocorrência #${id} excluída.`);
      const editandoId = $('#editOcId')?.value;
      if (editandoId && String(editandoId) === String(id)) {
        fecharEdicaoOcorrencia();
      }
      carregarMinhas();
    } catch (e) {
      toast(e.message || 'Não foi possível excluir a ocorrência.', 'erro');
      if (botao) botao.disabled = false;
    }
  }

  // ------------------------------------------------------------------
  // Painel de Ocorrências (Vigilância / Admin)
  // ------------------------------------------------------------------
  const estadoPainel = { pagina: 0, status: '', prioridade: '' };

  async function carregarPainel() {
    const caixa = $('#painelLista');
    if (!caixa) return;
    caixa.replaceChildren(aCarregar());
    try {
      const params = new URLSearchParams({ page: estadoPainel.pagina, size: 5 });
      if (estadoPainel.status) params.append('status', estadoPainel.status);
      if (estadoPainel.prioridade) params.append('prioridade', estadoPainel.prioridade);

      const pagina = await api(`/api/ocorrencias?${params.toString()}`);
      renderizarLista(caixa, pagina, { comAcao: 'vigilancia' });
      renderizarPaginacao($('#painelPager'), pagina, (n) => { estadoPainel.pagina = n; carregarPainel(); });
    } catch (e) {
      caixa.replaceChildren(mensagemErro(e));
    }
  }

  async function resolverOcorrencia(id, botao) {
    botao.disabled = true;
    try {
      await api(`/api/ocorrencias/${id}/resolver`, { method: 'PATCH' });
      toast(`Ocorrência #${id} marcada como resolvida.`);
      carregarPainel();
    } catch (e) {
      toast(e.message, 'erro');
      botao.disabled = false;
    }
  }

  // ------------------------------------------------------------------
  // Inicialização
  // ------------------------------------------------------------------
  document.addEventListener('DOMContentLoaded', () => {
    const formLogin = $('#formLogin');
    if (formLogin) formLogin.addEventListener('submit', entrar);

    const btnSair = $('#btnSair');
    if (btnSair) btnSair.addEventListener('click', () => sair());

    const formOcorrencia = $('#formOcorrencia');
    if (formOcorrencia) formOcorrencia.addEventListener('submit', registrarOcorrencia);

    const formEditarOcorrencia = $('#formEditarOcorrencia');
    if (formEditarOcorrencia) formEditarOcorrencia.addEventListener('submit', salvarEdicaoOcorrencia);

    const btnCancelarEdicao = $('#btnCancelarEdicao');
    if (btnCancelarEdicao) btnCancelarEdicao.addEventListener('click', fecharEdicaoOcorrencia);

    const formCadastrarAcs = $('#formCadastrarAcs');
    if (formCadastrarAcs) formCadastrarAcs.addEventListener('submit', cadastrarAcs);

    const filtroStatus = $('#filtroStatus');
    const filtroPrioridade = $('#filtroPrioridade');
    if (filtroStatus) {
      filtroStatus.addEventListener('change', (e) => {
        estadoPainel.status = e.target.value;
        estadoPainel.pagina = 0;
        carregarPainel();
      });
    }
    if (filtroPrioridade) {
      filtroPrioridade.addEventListener('change', (e) => {
        estadoPainel.prioridade = e.target.value;
        estadoPainel.pagina = 0;
        carregarPainel();
      });
    }

    // Tenta recuperar sessão anterior se houver token guardado
    const tokenSalvo = lerSessao();
    if (tokenSalvo) {
      api('/api/me', { token: tokenSalvo })
        .then((user) => {
          sessao = { token: tokenSalvo, user };
          montarInterface();
        })
        .catch(() => sair());
    }
	
	if ("serviceWorker" in navigator) {
	  window.addEventListener("load", () => {
	    navigator.serviceWorker
	      .register("/sw.js")
	      .catch((err) => console.error("Falha ao registrar Service Worker:", err));
	  });
	}
  });

})();