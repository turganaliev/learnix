import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Register from './Register';
import Login from './Login';
import Chat from './Chat';
import Courses from './Courses';
import CoursePage from './CoursePage';
import TeacherCourses from './TeacherCourses';
import ProtectedRoute from './ProtectedRoute';
import './App.css';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/register" element={<Register />} />
        <Route path="/login" element={<Login />} />

        <Route path="/courses" element={<ProtectedRoute><Courses /></ProtectedRoute>} />
        <Route path="/courses/:courseId" element={<ProtectedRoute><CoursePage /></ProtectedRoute>} />
        <Route
          path="/teach"
          element={
            <ProtectedRoute roles={['TEACHER', 'ADMIN']}>
              <TeacherCourses />
            </ProtectedRoute>
          }
        />
        <Route path="/chat" element={<ProtectedRoute><Chat /></ProtectedRoute>} />

        <Route path="/" element={<Navigate to="/courses" replace />} />
        <Route path="*" element={<Navigate to="/courses" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
