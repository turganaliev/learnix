import React, { useState, useEffect, useRef } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import api from './api';

const SESSION_KEY = 'dashboardSessionId';

/**
 * The assistant on the courses page.
 *
 * Unlike the lesson assistant there is no section to anchor the conversation
 * to, so the session id is kept here and sent back with each question. It is
 * also remembered in the browser so a reload does not start a new thread.
 */
function DashboardAssistant() {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [sessionId, setSessionId] = useState(() => {
    const stored = localStorage.getItem(SESSION_KEY);
    return stored ? Number(stored) : null;
  });
  const messagesEndRef = useRef(null);

  useEffect(() => {
    if (!sessionId) return;

    api.get(`/chat/sessions/${sessionId}`)
      .then(res => setMessages(res.data.map(toMessage)))
      .catch(() => {
        // The stored session is gone, so start a clean one.
        localStorage.removeItem(SESSION_KEY);
        setSessionId(null);
      });
    // Runs once: later sessionId changes come from sending a message, which
    // already appends to the list.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSend = async () => {
    if (!input.trim() || loading) return;

    const question = input;
    setMessages(prev => [...prev, { id: Date.now(), sender: 'user', text: question }]);
    setInput('');
    setLoading(true);

    try {
      const res = await api.post('/chat/request', {
        message: question,
        chatSessionId: sessionId,
        contextType: 'DASHBOARD'
      });

      setMessages(prev => [...prev, { id: Date.now() + 1, sender: 'ai', text: res.data.response }]);

      if (res.data.chatSessionId) {
        setSessionId(res.data.chatSessionId);
        localStorage.setItem(SESSION_KEY, String(res.data.chatSessionId));
      }
    } catch (err) {
      console.error('Dashboard assistant failed:', err);
      setMessages(prev => [...prev, {
        id: Date.now() + 1,
        sender: 'ai',
        text: 'Something went wrong. Please try again.'
      }]);
    } finally {
      setLoading(false);
    }
  };

  const handleReset = () => {
    localStorage.removeItem(SESSION_KEY);
    setSessionId(null);
    setMessages([]);
  };

  return (
    <>
      <div className="assistant-header">
        <span>Assistant</span>
        {messages.length > 0 && (
          <button className="btn-quiet btn-small" onClick={handleReset}>New chat</button>
        )}
      </div>

      <div className="assistant-messages">
        {messages.length === 0 && !loading && (
          <p className="assistant-empty">
            Ask about your courses — what to study next, or where you left off.
          </p>
        )}

        {messages.map(msg => (
          <div key={msg.id} className={`msg msg-${msg.sender}`}>
            <p className="msg-label">{msg.sender === 'user' ? 'You' : 'Assistant'}</p>
            {msg.sender === 'ai'
              ? <div className="msg-body"><ReactMarkdown remarkPlugins={[remarkGfm]}>{msg.text}</ReactMarkdown></div>
              : <p className="msg-body">{msg.text}</p>}
          </div>
        ))}

        {loading && <p className="thinking">Thinking…</p>}
        <div ref={messagesEndRef} />
      </div>

      <div className="assistant-composer">
        <input
          value={input}
          placeholder="Ask about your courses…"
          onChange={e => setInput(e.target.value)}
          onKeyDown={e => { if (e.key === 'Enter') handleSend(); }}
        />
        <button onClick={handleSend} disabled={loading}>Send</button>
      </div>
    </>
  );
}

function toMessage(msg, index) {
  return {
    id: index,
    sender: msg.sender === 'USER' ? 'user' : 'ai',
    text: msg.content
  };
}

export default DashboardAssistant;
