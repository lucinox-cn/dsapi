(() => {
  const state = {
    token: localStorage.getItem('dsapi_token') || '',
    user: null,
    currentConvId: null,
    captchaToken: null,
    scheme2JobId: null,
  };

  const $ = (id) => document.getElementById(id);
  const toast = (msg, type, ms) => (window.UiFeedback ? UiFeedback.toast(msg, type, ms) : alert(msg));
  const withLoading = (btn, fn, loadingText) =>
    (window.UiFeedback ? UiFeedback.withButtonLoading(btn, fn, loadingText) : fn());

  /** 导入 storageState 前端超时提示（毫秒） */
  const STORAGE_IMPORT_TIMEOUT_MS = 90000;
  const STORAGE_IMPORT_MAX_CHARS = 5 * 1024 * 1024;

  /** 聊天/用户侧隐晦提示；超管接口设置页可直接展示后端信息 */
  function friendlyError(err, opts = {}) {
    const raw = (err && err.message) ? String(err.message) : String(err || '操作失败');
    if (opts.verbose) return raw;
    if (/切换失败/.test(raw)) return '切换失败';
    if (/原密码|旧密码/.test(raw)) return '原密码不正确';
    if (/密码不符合|新密码/.test(raw)) return '密码不符合要求';
    if (/无权限|禁止|FORBIDDEN|403/.test(raw)) return '无权操作';
    if (/未登录|登录已失效|401|UNAUTHORIZED|DeepSeek|采集|Playwright|Cookie|输入框|会话失效/i.test(raw)) {
      return '操作失败，请稍后重试';
    }
    if (/网络|fetch|load failed/i.test(raw)) return '网络异常，请稍后重试';
    if (raw.length > 40) return '操作失败，请稍后重试';
    return raw;
  }

  async function api(path, options = {}) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    if (state.token) headers.Authorization = 'Bearer ' + state.token;
    const res = await fetch(path, Object.assign({}, options, { headers }));
    const ct = res.headers.get('content-type') || '';
    if (ct.includes('text/event-stream')) return res;
    const body = await res.json();
    if (body.code !== '0') throw new Error(body.message || '请求失败');
    return body.data;
  }

  function showMain() {
    $('login-view').classList.add('hidden');
    $('main-view').classList.remove('hidden');
    const role = state.user.role;
    document.querySelectorAll('.admin-only').forEach((el) => {
      el.classList.toggle('hidden', !(role === 'ADMIN' || role === 'SUPER_ADMIN'));
    });
    document.querySelectorAll('.super-only').forEach((el) => {
      el.classList.toggle('hidden', role !== 'SUPER_ADMIN');
    });
    $('user-meta').textContent = `${state.user.username} · ${role} · 余额 ${state.user.balance}`;
    if (window.UiFeedback) UiFeedback.bindRipple(document);
  }

  function switchTab(name) {
    document.querySelectorAll('.tab').forEach((b) => b.classList.toggle('active', b.dataset.tab === name));
    document.querySelectorAll('.tab-panel').forEach((p) => p.classList.add('hidden'));
    const panel = $('tab-' + name);
    if (panel) panel.classList.remove('hidden');
    if (name === 'chat') {
      loadConversations()
        .then(() => probeSwitches())
        .catch((e) => toast(friendlyError(e), 'error'));
    }
    if (name === 'keys') loadKeys().catch((e) => toast(friendlyError(e), 'error'));
    if (name === 'users') loadUsers().catch((e) => toast(friendlyError(e), 'error'));
    if (name === 'config') loadConfig().catch((e) => toast(friendlyError(e), 'error'));
    if (name === 'deepseek') {
      loadDsStatus().catch((e) => toast(e.message, 'error'));
      loadDiagnostics().catch(() => {});
    }
    if (name === 'password' && state.user && !$('pwd-target-id').value) {
      openPasswordPage(state.user.userId, true, state.user.username);
    }
  }

  $('login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    $('login-error').textContent = '';
    await withLoading($('btn-login'), async () => {
      try {
        const data = await api('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({
            username: $('login-username').value,
            password: $('login-password').value,
          }),
        });
        state.token = data.token;
        localStorage.setItem('dsapi_token', state.token);
        state.user = {
          userId: data.userId,
          username: data.username,
          role: data.role,
          balance: data.balance,
        };
        toast('登录成功', 'success');
        showMain();
        switchTab('chat');
      } catch (err) {
        $('login-error').textContent = err.message;
        toast(err.message, 'error');
      }
    });
  });

  $('btn-logout').addEventListener('click', async () => {
    await withLoading($('btn-logout'), async () => {
      try { await api('/api/auth/logout', { method: 'POST' }); } catch (_) {}
      localStorage.removeItem('dsapi_token');
      toast('已退出', 'info');
      location.reload();
    });
  });

  document.querySelectorAll('.tab').forEach((btn) => {
    btn.addEventListener('click', () => switchTab(btn.dataset.tab));
  });

  async function loadConversations() {
    const list = await api('/api/chat/conversations');
    const ul = $('conv-list');
    ul.innerHTML = '';
    list.forEach((c) => {
      const li = document.createElement('li');
      li.textContent = c.title || ('会话#' + c.id);
      if (c.id === state.currentConvId) li.classList.add('active');
      li.addEventListener('click', () => selectConv(c).catch((e) => toast(friendlyError(e), 'error')));
      ul.appendChild(li);
    });
  }

  async function selectConv(c) {
    state.currentConvId = c.id;
    $('sw-think').checked = !!c.deepThinking;
    $('sw-search').checked = !!c.smartSearch;
    await loadConversations();
    const msgs = await api('/api/chat/conversations/' + c.id + '/messages');
    const box = $('msg-list');
    box.innerHTML = '';
    msgs.forEach((m) => appendMsg(m.role, m.content));
    await probeSwitches();
  }

  /**
   * 初检 DeepSeek 网页开关，校正 UI（及当前会话库字段）。
   */
  async function probeSwitches() {
    try {
      let url = '/api/chat/switches';
      if (state.currentConvId) {
        url += '?conversationId=' + encodeURIComponent(state.currentConvId);
      }
      const st = await api(url);
      if (!st || !st.readable) {
        return;
      }
      if (typeof st.deepThinking === 'boolean') {
        $('sw-think').checked = st.deepThinking;
      }
      if (typeof st.smartSearch === 'boolean') {
        $('sw-search').checked = st.smartSearch;
      }
    } catch (_) {
      // 未就绪时不打断聊天；保持库/UI 现值
    }
  }

  function appendMsg(role, content) {
    const div = document.createElement('div');
    div.className = 'msg ' + role;
    div.textContent = (role === 'user' ? '我: ' : '助手: ') + content;
    $('msg-list').appendChild(div);
    $('msg-list').scrollTop = $('msg-list').scrollHeight;
    return div;
  }

  $('btn-new-chat').addEventListener('click', async () => {
    await withLoading($('btn-new-chat'), async () => {
      try {
        const c = await api('/api/chat/conversations', { method: 'POST', body: '{}' });
        toast('已创建', 'success');
        await selectConv(c);
      } catch (e) {
        toast(friendlyError(e), 'error');
      }
    });
  });

  async function syncSwitches() {
    if (!state.currentConvId) {
      toast('请先选择对话', 'warn');
      return;
    }
    await api('/api/chat/conversations/' + state.currentConvId + '/switches', {
      method: 'PUT',
      body: JSON.stringify({
        deepThinking: $('sw-think').checked,
        smartSearch: $('sw-search').checked,
      }),
    });
    toast('切换成功', 'success', 1400);
  }
  $('sw-think').addEventListener('change', () => {
    const prev = !$('sw-think').checked;
    syncSwitches().catch((e) => {
      $('sw-think').checked = prev;
      toast(friendlyError(e), 'error');
    });
  });
  $('sw-search').addEventListener('change', () => {
    const prev = !$('sw-search').checked;
    syncSwitches().catch((e) => {
      $('sw-search').checked = prev;
      toast(friendlyError(e), 'error');
    });
  });

  $('chat-input').addEventListener('keydown', (e) => {
    if (e.key !== 'Enter') return;
    if (e.ctrlKey) {
      // Ctrl+Enter 换行：插入换行符
      e.preventDefault();
      const ta = e.target;
      const start = ta.selectionStart;
      const end = ta.selectionEnd;
      const v = ta.value;
      ta.value = v.slice(0, start) + '\n' + v.slice(end);
      ta.selectionStart = ta.selectionEnd = start + 1;
      return;
    }
    e.preventDefault();
    $('chat-form').requestSubmit();
  });

  $('chat-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    await withLoading($('btn-send'), async () => {
      try {
        if (!state.currentConvId) {
          const c = await api('/api/chat/conversations', { method: 'POST', body: '{}' });
          state.currentConvId = c.id;
        }
        const content = $('chat-input').value.trim();
        if (!content) {
          toast('请输入内容', 'warn');
          return;
        }
        $('chat-input').value = '';
        appendMsg('user', content);
        const assistantEl = appendMsg('assistant', '正在回复');
        assistantEl.classList.add('streaming');
        const res = await fetch('/api/chat/completions', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: 'Bearer ' + state.token,
          },
          body: JSON.stringify({
            conversationId: state.currentConvId,
            content,
            deepThinking: $('sw-think').checked,
            smartSearch: $('sw-search').checked,
          }),
        });
        const reader = res.body.getReader();
        const decoder = new TextDecoder();
        let buf = '';
        let text = '';
        while (true) {
          const { value, done } = await reader.read();
          if (done) break;
          buf += decoder.decode(value, { stream: true });
          const parts = buf.split('\n\n');
          buf = parts.pop();
          for (const part of parts) {
            const lines = part.split('\n');
            let event = 'message';
            let data = '';
            for (const line of lines) {
              if (line.startsWith('event:')) event = line.slice(6).trim();
              if (line.startsWith('data:')) data += line.slice(5).trim();
            }
            if (event === 'final') {
              let chunk = data;
              try {
                const obj = JSON.parse(data);
                if (obj && typeof obj.t === 'string') chunk = obj.t;
              } catch (_) {}
              text = chunk || '';
              assistantEl.classList.remove('streaming');
              assistantEl.textContent = '助手: ' + text;
            }
            if (event === 'delta') {
              let chunk = data;
              try {
                const obj = JSON.parse(data);
                if (obj && typeof obj.t === 'string') chunk = obj.t;
              } catch (_) {}
              text += chunk || '';
              assistantEl.classList.remove('streaming');
              assistantEl.textContent = '助手: ' + text;
            }
            if (event === 'error') {
              let msg = data;
              try {
                const obj = JSON.parse(data);
                msg = obj.message || data;
                if (obj.invalidateSession) {
                  toast('登录状态已失效，请重新处理', 'error');
                } else {
                  toast(friendlyError({ message: msg }), 'error');
                }
              } catch (_) {
                toast(friendlyError({ message: msg }), 'error');
              }
              assistantEl.classList.remove('streaming');
              assistantEl.textContent = '助手: （失败）';
            }
          }
        }
        assistantEl.classList.remove('streaming');
        if (!text && !assistantEl.textContent.includes('失败')) {
          assistantEl.textContent = '助手: （无内容）';
          toast('暂时无法显示回复，请重试', 'warn', 2500);
        } else if (text) {
          toast('完成', 'success', 1200);
        }
        loadConversations();
      } catch (err) {
        toast(friendlyError(err), 'error');
      }
    });
  });

  async function loadKeys() {
    const list = await api('/api/apikeys');
    const tb = $('key-table').querySelector('tbody');
    tb.innerHTML = '';
    list.forEach((k) => {
      const tr = document.createElement('tr');
      tr.innerHTML = `<td>${k.id}</td><td>${k.name || ''}</td><td>${k.keyMask}</td><td></td>`;
      const btn = document.createElement('button');
      btn.textContent = '删除';
      btn.onclick = async () => {
        await withLoading(btn, async () => {
          await api('/api/apikeys/' + k.id, { method: 'DELETE' });
          toast('已删除 Key', 'success');
          loadKeys();
        });
      };
      tr.lastChild.appendChild(btn);
      tb.appendChild(tr);
    });
  }

  $('key-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.submitter || $('key-form').querySelector('button');
    await withLoading(btn, async () => {
      try {
        const name = ($('key-name').value || '').trim();
        if (!name) {
          toast('请填写备注名', 'warn');
          return;
        }
        const body = { name };
        const owner = $('key-owner').value.trim();
        if (owner) body.ownerUserId = Number(owner);
        const data = await api('/api/apikeys', { method: 'POST', body: JSON.stringify(body) });
        $('key-once').textContent = '请立即保存完整 Key（仅展示一次）：' + data.apiKey;
        toast('已创建', 'success');
        loadKeys();
      } catch (err) {
        toast(friendlyError(err), 'error');
      }
    });
  });

  async function loadUsers() {
    const list = await api('/api/users');
    const tb = $('user-table').querySelector('tbody');
    tb.innerHTML = '';
    list.forEach((u) => {
      const tr = document.createElement('tr');
      tr.innerHTML = `<td>${u.id}</td><td>${u.username}</td><td>${u.phone}</td><td>${u.role}</td><td>${u.balance}</td><td></td>`;
      const ops = tr.lastChild;
      if (state.user.role === 'SUPER_ADMIN' && u.role !== 'SUPER_ADMIN') {
        const roleBtn = document.createElement('button');
        roleBtn.textContent = u.role === 'ADMIN' ? '降为USER' : '升为ADMIN';
        roleBtn.onclick = async () => {
          await withLoading(roleBtn, async () => {
            try {
              await api('/api/users/' + u.id + '/role', {
                method: 'PUT',
                body: JSON.stringify({ role: u.role === 'ADMIN' ? 'USER' : 'ADMIN' }),
              });
              toast('已更新', 'success');
              loadUsers();
            } catch (err) {
              toast(friendlyError(err), 'error');
            }
          });
        };
        ops.appendChild(roleBtn);
      }
      const canResetPwd = (state.user.role === 'SUPER_ADMIN' && u.role !== 'SUPER_ADMIN')
        || (state.user.role === 'ADMIN' && u.role === 'USER')
        || (Number(state.user.userId) === Number(u.id));
      if (canResetPwd) {
        const pwdBtn = document.createElement('button');
        pwdBtn.textContent = '改密';
        pwdBtn.onclick = () => openPasswordPage(u.id, Number(state.user.userId) === Number(u.id), u.username);
        ops.appendChild(pwdBtn);
      }
      const balBtn = document.createElement('button');
      balBtn.textContent = '改余额';
      balBtn.onclick = async () => {
        const mode = prompt('模式 SET/INCR/DECR', 'SET');
        const amount = prompt('金额', '10');
        if (!mode || amount == null) return;
        await withLoading(balBtn, async () => {
          try {
            await api('/api/users/' + u.id + '/balance', {
              method: 'PUT',
              body: JSON.stringify({ mode, amount: Number(amount) }),
            });
            toast('已更新', 'success');
            loadUsers();
          } catch (err) {
            toast(friendlyError(err), 'error');
          }
        });
      };
      ops.appendChild(balBtn);
      const delBtn = document.createElement('button');
      delBtn.textContent = '删除';
      delBtn.onclick = async () => {
        await withLoading(delBtn, async () => {
          try {
            await api('/api/users/' + u.id, { method: 'DELETE' });
            toast('已删除', 'success');
            loadUsers();
          } catch (err) {
            toast(friendlyError(err), 'error');
          }
        });
      };
      ops.appendChild(delBtn);
      tb.appendChild(tr);
    });
  }

  function openPasswordPage(userId, isSelf, username) {
    $('pwd-target-id').value = String(userId);
    $('pwd-page-title').textContent = isSelf ? '修改密码' : ('重置密码 · ' + (username || userId));
    $('pwd-page-desc').textContent = isSelf
      ? '请输入原密码并设置新密码（至少 4 位）'
      : '正在为用户「' + (username || userId) + '」设置新密码（至少 4 位）';
    $('pwd-old-wrap').classList.toggle('hidden', !isSelf);
    $('pwd-old').value = '';
    $('pwd-new').value = '';
    $('pwd-new2').value = '';
    $('pwd-error').textContent = '';
    switchTab('password');
  }

  $('pwd-cancel').addEventListener('click', () => {
    $('pwd-target-id').value = '';
    switchTab(state.user && (state.user.role === 'ADMIN' || state.user.role === 'SUPER_ADMIN') ? 'users' : 'chat');
  });

  $('pwd-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    await withLoading($('pwd-save'), async () => {
      try {
        const id = Number($('pwd-target-id').value || state.user.userId);
        const isSelf = state.user && Number(state.user.userId) === id;
        const neu = $('pwd-new').value;
        const neu2 = $('pwd-new2').value;
        if (!neu || neu.length < 4) {
          $('pwd-error').textContent = '密码不符合要求';
          return;
        }
        if (neu !== neu2) {
          $('pwd-error').textContent = '两次输入不一致';
          return;
        }
        const body = { newPassword: neu };
        if (isSelf) body.oldPassword = $('pwd-old').value;
        await api('/api/users/' + id + '/password', { method: 'PUT', body: JSON.stringify(body) });
        toast('已更新', 'success');
        $('pwd-target-id').value = '';
        switchTab('chat');
      } catch (err) {
        const msg = friendlyError(err);
        $('pwd-error').textContent = msg;
        toast(msg, 'error');
      }
    });
  });

  $('user-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.submitter || $('user-form').querySelector('button');
    await withLoading(btn, async () => {
      try {
        await api('/api/users', {
          method: 'POST',
          body: JSON.stringify({
            username: $('u-name').value,
            password: $('u-pass').value,
            phone: $('u-phone').value,
          }),
        });
        e.target.reset();
        toast('已创建', 'success');
        loadUsers();
      } catch (err) {
        toast(friendlyError(err), 'error');
      }
    });
  });

  async function loadConfig() {
    const cfg = await api('/api/config');
    $('cfg-price').value = cfg.unitPrice;
    $('cfg-gift').value = cfg.giftBalance;
  }

  $('config-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.submitter || $('config-form').querySelector('button');
    await withLoading(btn, async () => {
      try {
        await api('/api/config', {
          method: 'PUT',
          body: JSON.stringify({
            unitPrice: Number($('cfg-price').value),
            giftBalance: Number($('cfg-gift').value),
          }),
        });
        toast('配置已保存', 'success');
      } catch (err) {
        toast(err.message, 'error');
      }
    });
  });

  function setDsStatus(active, text, detail) {
    const el = $('ds-status');
    el.className = 'status-pill ' + (active ? 'ok' : 'bad');
    el.textContent = text;
    $('ds-status-detail').textContent = detail || '';
  }

  function setScheme2Step(n) {
    [1, 2, 3].forEach((i) => {
      const el = $('s2-step' + i);
      el.classList.remove('active', 'done');
      if (i < n) el.classList.add('done');
      if (i === n) el.classList.add('active');
    });
  }

  async function loadDsStatus() {
    const st = await api('/api/deepseek/status');
    if (st.chatReady) {
      setDsStatus(true, '已登录·可聊天', `方案 ${st.loginScheme || '-'} · ${st.stage || 'DONE'}`);
    } else if (st.active) {
      const el = $('ds-status');
      el.className = 'status-pill wait';
      el.textContent = '已登录·聊天未就绪';
      $('ds-status-detail').textContent = st.message || '请重新方案2确认，或重开登录窗口';
    } else {
      setDsStatus(false, '未登录', st.message || '请使用方案1或方案2登录');
    }
    const vis = $('browser-vis-status');
    if (vis) {
      if (st.browserVisible === true) vis.textContent = '当前：浏览器可见（有头）';
      else if (st.browserVisible === false) vis.textContent = '当前：浏览器隐藏（无头）';
      else vis.textContent = '当前：未知（登录后可切换）';
    }
  }

  async function setBrowserVisible(visible) {
    const btn = visible ? $('btn-browser-show') : $('btn-browser-hide');
    await withLoading(btn, async () => {
      try {
        const st = await api('/api/deepseek/browser/visibility', {
          method: 'POST',
          body: JSON.stringify({ visible }),
        });
        toast(st.message || (visible ? '已显示浏览器' : '已隐藏浏览器'), 'success');
        await loadDsStatus();
      } catch (e) {
        toast(e.message || '切换失败', 'error');
      }
    });
  }

  $('btn-browser-show').addEventListener('click', () => setBrowserVisible(true));
  $('btn-browser-hide').addEventListener('click', () => setBrowserVisible(false));

  const btnClearAll = $('btn-clear-all-history');
  if (btnClearAll) {
    btnClearAll.addEventListener('click', async () => {
      const ok = window.confirm(
        '确定清空所有用户的历史对话吗？\n将删除本系统全部会话与消息（不可恢复），不影响 DeepSeek 登录态与 API Key。'
      );
      if (!ok) return;
      await withLoading(btnClearAll, async () => {
        try {
          const r = await api('/api/chat/conversations/clear-all', {
            method: 'POST',
            body: JSON.stringify({ confirm: true }),
          });
          state.currentConvId = null;
          const box = $('msg-list');
          if (box) box.innerHTML = '';
          await loadConversations();
          toast(
            `已清空：会话 ${r.conversationCount || 0}，消息 ${r.messageCount || 0}`,
            'success',
            2800
          );
        } catch (e) {
          toast(friendlyError(e), 'error');
        }
      });
    });
  }

  async function loadDiagnostics() {
    const list = await api('/api/deepseek/login/diagnostics');
    const tb = $('ds-diag-table').querySelector('tbody');
    tb.innerHTML = '';
    list.forEach((d) => {
      const tr = document.createElement('tr');
      tr.innerHTML = `<td>${d.createTime || ''}</td><td>${d.loginScheme}</td><td>${d.stageCode || ''}</td><td>${d.successFlag ? '成功' : '失败'}</td><td>${d.errorMsg || d.pageUrl || ''}</td>`;
      tb.appendChild(tr);
    });
  }

  $('btn-ds-diag').addEventListener('click', async () => {
    await withLoading($('btn-ds-diag'), async () => {
      try {
        await loadDiagnostics();
        toast('诊断已刷新', 'info', 1200);
      } catch (e) {
        toast(e.message, 'error');
      }
    });
  });

  $('ds1-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    await withLoading($('btn-ds1'), async () => {
      try {
        const data = await api('/api/deepseek/login/scheme1', {
          method: 'POST',
          body: JSON.stringify({
            dsAccount: $('ds-account').value,
            dsPassword: $('ds-password').value,
            headed: true,
          }),
        });
        $('ds1-hint').textContent = [data.message, data.diagnosticHint, data.stage].filter(Boolean).join(' · ');
        if (data.loginStatus === 'SUCCESS') {
          toast('方案1登录成功', 'success');
          $('btn-ds1-wait').classList.add('hidden');
          loadDsStatus();
          loadDiagnostics();
          return;
        }
        if (data.loginStatus === 'NEED_CAPTCHA') {
          state.captchaToken = data.sessionToken;
          $('btn-ds1-wait').classList.remove('hidden');
          toast('请在弹出窗口完成验证，然后点「我已完成验证」', 'warn', 5000);
          return;
        }
        toast(data.message || '登录失败', 'error');
        loadDiagnostics();
      } catch (err) {
        toast(err.message, 'error');
      }
    });
  });

  $('btn-ds1-wait').addEventListener('click', async () => {
    await withLoading($('btn-ds1-wait'), async () => {
      try {
        const data = await api('/api/deepseek/login/scheme1/wait', {
          method: 'POST',
          body: JSON.stringify({ sessionToken: state.captchaToken, timeoutMs: 45000 }),
        });
        $('ds1-hint').textContent = data.message || '';
        if (data.loginStatus === 'SUCCESS') {
          toast('验证完成，登录成功', 'success');
          $('btn-ds1-wait').classList.add('hidden');
          loadDsStatus();
        } else {
          toast(data.message || '仍未登录成功', 'warn');
        }
        loadDiagnostics();
      } catch (err) {
        toast(err.message, 'error');
      }
    });
  });

  $('btn-ds2-start').addEventListener('click', async () => {
    await withLoading($('btn-ds2-start'), async () => {
      try {
        const data = await api('/api/deepseek/login/scheme2/start', { method: 'POST' });
        state.scheme2JobId = data.jobId;
        $('btn-ds2-confirm').disabled = false;
        setScheme2Step(2);
        $('ds2-hint').textContent = data.message || '请在弹出窗口登录';
        $('ds-status').className = 'status-pill wait';
        $('ds-status').textContent = '等待登录';
        toast('已打开登录窗口', 'info');
        pollScheme2();
      } catch (err) {
        toast(err.message, 'error');
      }
    });
  });

  let scheme2Timer = null;
  async function pollScheme2() {
    if (scheme2Timer) clearInterval(scheme2Timer);
    scheme2Timer = setInterval(async () => {
      if (!state.scheme2JobId) return;
      try {
        const st = await api('/api/deepseek/login/scheme2/status?jobId=' + encodeURIComponent(state.scheme2JobId));
        $('ds2-hint').textContent = st.message || '';
        if (st.loginStatus === 'LOGGED_IN_DETECTED') {
          setScheme2Step(3);
          toast('已检测到登录，请点击「我已登录」', 'success', 2500);
        }
      } catch (_) {
        // ignore transient
      }
    }, 2500);
  }

  $('btn-ds2-confirm').addEventListener('click', async () => {
    await withLoading($('btn-ds2-confirm'), async () => {
      try {
        const data = await api('/api/deepseek/login/scheme2/confirm', {
          method: 'POST',
          body: JSON.stringify({ jobId: state.scheme2JobId }),
        });
        if (scheme2Timer) clearInterval(scheme2Timer);
        setScheme2Step(3);
        $('s2-step3').classList.add('done');
        toast(data.message || '登录态已保存', 'success');
        loadDsStatus();
        loadDiagnostics();
      } catch (err) {
        toast(err.message, 'error');
      }
    });
  });

  /**
   * 轻量校验粘贴的 storageState 文本。
   * @returns {{ok:boolean, message?:string}}
   */
  function validateStoragePaste(text) {
    if (text == null || !String(text).trim()) {
      return { ok: false, message: '请先粘贴 deepseek-storage.json 全文' };
    }
    const t = String(text).trim();
    if (t.length > STORAGE_IMPORT_MAX_CHARS) {
      return { ok: false, message: '内容过大（超过 5MB），请确认粘贴的是 storage 文件' };
    }
    if (t.charAt(0) === '[') {
      return { ok: false, message: '这是 Cookie 数组，请改用下方「粘贴 Cookie JSON」；本入口需要含 cookies/origins 的对象' };
    }
    if (t.charAt(0) !== '{') {
      return { ok: false, message: '格式不对：应以 { 开头（Playwright storageState JSON）' };
    }
    return { ok: true };
  }

  function bindDeepSeekStorageImport() {
    const btn = $('btn-ds2-storage');
    if (!btn) {
      console.warn('[dsapi] #btn-ds2-storage 不存在，跳过导入绑定（请强刷或检查 HTML）');
      return;
    }
    btn.addEventListener('click', async () => {
      const raw = $('ds2-storage') ? $('ds2-storage').value : '';
      const check = validateStoragePaste(raw);
      if (!check.ok) {
        toast(check.message, 'warn');
        if ($('ds2-hint')) $('ds2-hint').textContent = check.message;
        return;
      }
      toast('开始导入 storageState，可能需要数十秒…', 'info', 4500);
      if ($('ds2-hint')) {
        $('ds2-hint').textContent = '导入中：正在写入并恢复会话，请勿关闭页面…';
      }
      const importPromise = withLoading(btn, async () => {
        try {
          const data = await api('/api/deepseek/login/storage-state', {
            method: 'POST',
            body: JSON.stringify({ storageStateJson: String(raw).trim() }),
          });
          toast(data.message || 'storageState 已导入', 'success');
          if ($('ds2-hint')) {
            $('ds2-hint').textContent = data.diagnosticHint || data.message || '导入成功';
          }
          loadDsStatus();
          loadDiagnostics();
        } catch (err) {
          toast(err.message, 'error');
          if ($('ds2-hint')) $('ds2-hint').textContent = err.message || '导入失败';
        }
      }, '导入中…');

      const timeoutPromise = new Promise((resolve) => {
        setTimeout(() => resolve({ timedOut: true }), STORAGE_IMPORT_TIMEOUT_MS);
      });
      const raced = await Promise.race([
        importPromise.then(() => ({ timedOut: false })),
        timeoutPromise,
      ]);
      if (raced && raced.timedOut && btn.dataset.loading === '1') {
        toast('导入仍在进行（已超过 90 秒），请稍候或查看「最近登录诊断」', 'warn', 6000);
        if ($('ds2-hint')) {
          $('ds2-hint').textContent = '导入耗时较长，仍在等待服务器恢复会话…';
        }
      }
    });
  }
  bindDeepSeekStorageImport();

  const btnDs2Advanced = $('btn-ds2-advanced');
  if (btnDs2Advanced) {
    btnDs2Advanced.addEventListener('click', async () => {
      await withLoading(btnDs2Advanced, async () => {
        try {
          await api('/api/deepseek/login/scheme2', {
            method: 'POST',
            body: JSON.stringify({ sessionPayload: $('ds2-payload').value }),
          });
          toast('高级模式：会话已保存', 'success');
          loadDsStatus();
        } catch (err) {
          toast(err.message, 'error');
        }
      });
    });
  }

  (async function boot() {
    if (window.UiFeedback) UiFeedback.bindRipple(document);
    if (!state.token) return;
    try {
      state.user = await api('/api/auth/me');
      showMain();
      switchTab('chat');
    } catch (_) {
      localStorage.removeItem('dsapi_token');
    }
  })();
})();
