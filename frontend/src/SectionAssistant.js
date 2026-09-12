import React, { useState, useEffect, useRef } from 'react';
import ReactMarkdown from 'react-markdown';
import api from './api';
import remarkGfm from 'remark-gfm';

function SectionAssistant({ sectionId }) {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const messagesEndRef = useRef(null);

  useEffect(() => {
    api.get(`/chat/sections/${sectionId}/messages`)
      .then(res => setMessages(res.data.map((msg, i) => ({
        id: i,
        sender: msg.sender === 'USER' ? 'user' : 'ai',
        text: msg.content
      }))))
      .catch(err => console.error('Error loading section chat:', err));
  }, [sectionId]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSend = async () => {
    if (!input.trim()) return;

    const question = input;
    setMessages(prev => [...prev, { id: Date.now(), sender: 'user', text: question }]);
    setInput('');
    setLoading(true);

    try {
      const res = await api.post('/chat/request', { message: question, sectionId });
      setMessages(prev => [...prev, { id: Date.now() + 1, sender: 'ai', text: res.data.response }]);
    } catch (err) {
      console.error('Error:', err);
      setMessages(prev => [...prev, { id: Date.now() + 1, sender: 'ai', text: 'Something went wrong. Please try again.' }]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <>
      <div className="assistant-header">Assistant</div>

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
        <button onClick={handleSend}>Send</button>
      </div>
    </>
  );
}

export default SectionAssistant;