import React, { useState, useEffect, useRef } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import api from './api';

/**
 * The assistant beside a lesson.
 *
 * Only the section id is ever sent. The server finds the conversation that
 * belongs to this student and this section, or opens one on the first
 * question, so there is no session id to keep track of here.
 */
function SectionAssistant({ sectionId }) {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [clearing, setClearing] = useState(false);
  const messagesEndRef = useRef(null);

  useEffect(() => {
    let cancelled = false;

    setMessages([]);
    api.get(`/chat/sections/${sectionId}/messages`)
      .then(res => {
        if (cancelled) return;
        setMessages(res.data.map((msg, index) => ({
          id: index,
          sender: msg.sender === 'USER' ? 'user' : 'ai',
          text: msg.content
        })));
      })
      .catch(err => console.error('Error loading section chat:', err));

    // Switching sections quickly must not let an older response overwrite the
    // newer section's history.
    return () => { cancelled = true; };
  }, [sectionId]);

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
      const res = await api.post('/chat/request', { message: question, sectionId });
      setMessages(prev => [...prev, { id: Date.now() + 1, sender: 'ai', text: res.data.response }]);
    } catch (err) {
      console.error('Section assistant failed:', err);
      setMessages(prev => [...prev, {
        id: Date.now() + 1,
        sender: 'ai',
        text: 'Something went wrong. Please try again.'
      }]);
    } finally {
      setLoading(false);
    }
  };

  const handleClear = async () => {
    setClearing(true);
    try {
      await api.delete(`/chat/sections/${sectionId}/messages`);
      setMessages([]);
    } catch (err) {
      console.error('Could not clear the conversation:', err);
    } finally {
      setClearing(false);
    }
  };

  return (
    <>
      <div className="assistant-header">
        <span>Assistant</span>
        {messages.length > 0 && (
          <button className="btn-quiet btn-small" onClick={handleClear} disabled={clearing}>
            {clearing ? 'Clearing…' : 'New chat'}
          </button>
        )}
      </div>

      <div className="assistant-messages">
        {messages.length === 0 && !loading && (
          <p className="assistant-empty">Ask anything about this lesson.</p>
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
          placeholder="Ask about this lesson…"
          onChange={e => setInput(e.target.value)}
          onKeyDown={e => { if (e.key === 'Enter') handleSend(); }}
        />
        <button onClick={handleSend} disabled={loading}>Send</button>
      </div>
    </>
  );
}

export default SectionAssistant;
