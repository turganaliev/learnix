import React, { useState } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import api from './api';
import useBackendWakeup from './useBackendWakeup';

/** Seeded on first start by DataSeeder; see that class for why this is public. */
const DEMO_PASSWORD = 'learnix123';

function Login() {
  const [formData, setFormData] = useState({ username: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const message = location.state?.message;
  const waking = useBackendWakeup();

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const signIn = async (credentials) => {
    setBusy(true);
    setError('');

    try {
      const response = await api.post('/users/login', credentials);
      localStorage.setItem('token', response.data.token);
      // The role decides whether the teaching page is offered. The server
      // enforces it regardless; this only shapes the navigation.
      localStorage.setItem('role', response.data.role || '');
      localStorage.setItem('username', response.data.username || '');
      navigate('/courses');
    } catch (err) {
      console.error('Error:', err);
      setError(describeSignInError(err));
    } finally {
      setBusy(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    signIn(formData);
  };

  const signInAsDemo = (username) => signIn({ username, password: DEMO_PASSWORD });

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Welcome back</h1>
        <p className="auth-sub">Sign in to continue where you left off.</p>

        {message && <p className="notice notice-warn">{message}</p>}

        {waking && (
          <p className="notice notice-warn">
            Waking the server up — this takes about a minute on the free tier.
          </p>
        )}

        <form onSubmit={handleSubmit}>
          <input name="username" placeholder="Username" onChange={handleChange} />
          <input name="password" type="password" placeholder="Password" onChange={handleChange} />
          <button type="submit" disabled={busy}>Sign in</button>
        </form>

        <div className="demo-block">
          <p className="demo-label">Or look around with a demo account</p>
          <div className="demo-buttons">
            <button className="btn-quiet" disabled={busy} onClick={() => signInAsDemo('demo.student')}>
              As a student
            </button>
            <button className="btn-quiet" disabled={busy} onClick={() => signInAsDemo('demo.teacher')}>
              As a teacher
            </button>
          </div>
          <p className="demo-hint">
            The teacher account can write and edit course material.
          </p>
        </div>

        <p className="auth-alt">
          New here? <Link to="/register">Create an account</Link>
        </p>

        {error && <p className="field-error">{error}</p>}
      </div>
    </div>
  );
}

/**
 * A timed-out request means the server never answered, which is not the same
 * as the wrong password — saying so saves the visitor retyping a name that was
 * right all along.
 */
function describeSignInError(err) {
  if (err?.code === 'ECONNABORTED' || !err?.response) {
    return 'The server did not respond. It may still be starting up — try again in a moment.';
  }
  return 'Invalid username or password';
}

export default Login;
