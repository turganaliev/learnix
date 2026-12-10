import React from 'react';
import { Navigate } from 'react-router-dom';

function ProtectedRoute({ children }) {
  const token = localStorage.getItem('token');

  if (!token) {
    return <Navigate to="/login" replace state={{ message: 'You must be signed in to view this page.' }} />;
  }

  return children;
}

export default ProtectedRoute;