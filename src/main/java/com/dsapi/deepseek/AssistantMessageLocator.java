package com.dsapi.deepseek;

import com.microsoft.playwright.Page;

/**
 * 定位主对话区最后一条助手正文（多段落拼接），排除侧栏与标题节点。
 */
public class AssistantMessageLocator {

    private final Page page;

    public AssistantMessageLocator(Page page) {
        this.page = page;
    }

    /**
     * 读取主聊天区最后一条助手消息全文（保留换行）；失败返回 null。
     */
    public String readLastAssistantBody() {
        try {
            Object result = page.evaluate("""
                    () => {
                      const inSidebar = (el) => {
                        if (!el) return true;
                        let n = el;
                        while (n) {
                          const cls = (n.className && String(n.className)) || '';
                          const id = n.id || '';
                          const role = n.getAttribute && n.getAttribute('role');
                          if (/sidebar|side-bar|history|session-list|conversation-list|nav/i.test(cls + ' ' + id)) {
                            return true;
                          }
                          if (role === 'navigation' || role === 'complementary') return true;
                          n = n.parentElement;
                        }
                        return false;
                      };
                      const isTitleNode = (el) => {
                        if (!el) return true;
                        const cls = (el.className && String(el.className)) || '';
                        return /chat-title|conversation-title|session-title|header-title/i.test(cls);
                      };
                      const pickText = (el) => ((el && (el.innerText || el.textContent)) || '').trim();
                      const collectMultiline = (root) => {
                        if (!root) return '';
                        const blocks = Array.from(root.querySelectorAll('p,li,pre,h1,h2,h3,h4,.ds-markdown,[class*="markdown"]'))
                          .filter(el => !isTitleNode(el));
                        if (blocks.length >= 2) {
                          const lines = [];
                          const seen = new Set();
                          for (const b of blocks) {
                            // 跳过被父 markdown 已覆盖的子节点，避免重复
                            let parentCovered = false;
                            for (const other of blocks) {
                              if (other !== b && other.contains(b) && pickText(other).length >= pickText(b).length) {
                                parentCovered = true;
                                break;
                              }
                            }
                            if (parentCovered) continue;
                            const t = pickText(b);
                            if (t && !seen.has(t)) {
                              seen.add(t);
                              lines.push(t);
                            }
                          }
                          if (lines.length) return lines.join('\\n');
                        }
                        return pickText(root);
                      };

                      const byRole = Array.from(document.querySelectorAll(
                        '[data-message-role="assistant"],[data-role="assistant"]'
                      )).filter(el => !inSidebar(el) && !isTitleNode(el));
                      if (byRole.length) {
                        const last = byRole[byRole.length - 1];
                        const md = last.querySelector('.ds-markdown,[class*="markdown"]') || last;
                        const t = collectMultiline(md);
                        if (t) return t;
                      }

                      const mds = Array.from(document.querySelectorAll('.ds-markdown'))
                        .filter(el => !inSidebar(el) && !isTitleNode(el));
                      if (mds.length) {
                        const t = collectMultiline(mds[mds.length - 1]);
                        if (t) return t;
                      }

                      const assistants = Array.from(document.querySelectorAll('[class*="assistant"]'))
                        .filter(el => !inSidebar(el) && !isTitleNode(el) && pickText(el).length > 0);
                      if (assistants.length) {
                        const t = collectMultiline(assistants[assistants.length - 1]);
                        if (t) return t;
                      }
                      return null;
                    }
                    """);
            if (result == null || "null".equals(String.valueOf(result))) {
                return null;
            }
            String text = String.valueOf(result).trim();
            return text.isEmpty() ? null : text;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 读取当前对话标题，用于剥离噪声。
     */
    public String readChatTitleIfAny() {
        try {
            Object result = page.evaluate("""
                    () => {
                      const pick = (el) => ((el && (el.innerText || el.textContent)) || '').trim();
                      const selected = document.querySelector(
                        '[class*="sidebar"] [class*="active"],[class*="sidebar"] [class*="selected"],[class*="history"] [class*="active"]'
                      );
                      if (selected) {
                        const t = pick(selected).split('\\n')[0].trim();
                        if (t && t.length < 80) return t;
                      }
                      const titleEl = document.querySelector(
                        'header h1, header h2, [class*="chat-title"],[class*="conversation-title"],[class*="session-title"]'
                      );
                      if (titleEl) {
                        const t = pick(titleEl).split('\\n')[0].trim();
                        if (t && t.length < 80) return t;
                      }
                      return null;
                    }
                    """);
            if (result == null || "null".equals(String.valueOf(result))) {
                return null;
            }
            String text = String.valueOf(result).trim();
            return text.isEmpty() ? null : text;
        } catch (Exception e) {
            return null;
        }
    }
}
