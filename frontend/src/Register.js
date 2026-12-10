import React, { useState } from 'react';
import api from './api';
import useBackendWakeup from './useBackendWakeup';
import { Link, useNavigate } from 'react-router-dom';

function Register() {
  const navigate = useNavigate();
  const [formData, setFormData] = useState({
    firstName: '',
    lastName: '',
    username: '',
    email: '',
    password: ''
  });
  const [errors, setErrors] = useState([]);
  const waking = useBackendWakeup();

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      await api.post('/users/register', formData);
      navigate('/login', { state: { message: 'Account created. Please sign in.'} });
    } catch (error) {
      console.error('Error:', error);
      setErrors(toMessages(error));
    }
  };

    return (
      <div className="auth-page">
        <div className="auth-card">
          <h1>Create your account</h1>
          <p className="auth-sub">Start asking questions about what you're studying.</p>

          {waking && (
            <p className="notice notice-warn">
              Waking the server up — this takes about a minute on the free tier.
            </p>
          )}

          <form onSubmit={handleSubmit}>
            <input name="firstName" placeholder="First name" onChange={handleChange} />
            <input name="lastName" placeholder="Last name" onChange={handleChange} />
            <input name="username" placeholder="Username" onChange={handleChange} />
            <input name="email" placeholder="Email" onChange={handleChange} />
            <input name="password" type="password" placeholder="Password" onChange={handleChange} />
            <button type="submit">Create account</button>
          </form>
          <p className="auth-alt">
            Already have an account? <Link to="/login">Sign in</Link>
          </p>

          {errors.map((message, index) => (
            <p key={index} className="field-error">{message}</p>
          ))}
        </div>
      </div>
    );
}

/**
 * The API answers a validation failure with a field/message object and most
 * other failures with a plain string. Both arrive here, so normalise to a list
 * of lines before rendering — iterating a string yields one letter per entry.
 */
function toMessages(error) {
  const data = error?.response?.data;

  if (data && typeof data === 'object') {
    return Object.values(data);
  }
  if (typeof data === 'string' && data.trim()) {
    return [data];
  }
  if (error?.code === 'ECONNABORTED' || !error?.response) {
    return ['The server did not respond. It may still be starting up — try again in a moment.'];
  }
  return ['Registration failed. Please try again.'];
}

export default Register;