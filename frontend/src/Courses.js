import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import api from './api';

function Courses() {
  const [courses, setCourses] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get('/courses')
      .then(res => setCourses(res.data))
      .catch(err => console.error('Error loading courses:', err))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <p>Loading…</p>;

  return (
    <div className="courses-page">
      <h1>Courses</h1>
      {courses.map(course => (
        <Link key={course.id} to={`/courses/${course.id}`} className="course-card">
          <h2>{course.title}</h2>
          <p>{course.description}</p>
        </Link>
      ))}
    </div>
  );
}

export default Courses;