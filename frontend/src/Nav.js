import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';

const linkClass = ({ isActive }) =>
  isActive ? 'topbar-link topbar-link-active' : 'topbar-link';

function Nav() {
  const navigate = useNavigate();
  const role = localStorage.getItem('role');
  const username = localStorage.getItem('username');

  const canTeach = role === 'TEACHER' || role === 'ADMIN';

  const signOut = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    localStorage.removeItem('username');
    navigate('/login');
  };

  return (
    <header className="topbar">
      <span className="brand">Learnix</span>

      <nav className="topbar-links">
        <NavLink to="/courses" className={linkClass}>Courses</NavLink>
        <NavLink to="/chat" className={linkClass}>Assistant</NavLink>
        {canTeach && <NavLink to="/teach" className={linkClass}>Teach</NavLink>}
      </nav>

      <div className="topbar-right">
        {username && <span className="topbar-user">{username}</span>}
        <button className="btn-quiet" onClick={signOut}>Sign out</button>
      </div>
    </header>
  );
}

export default Nav;
