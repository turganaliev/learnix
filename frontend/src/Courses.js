import React, { useState, useEffect, useCallback } from 'react';
import { Link } from 'react-router-dom';
import Nav from './Nav';
import DashboardAssistant from './DashboardAssistant';
import api from './api';

function Courses() {
  const [courses, setCourses] = useState([]);
  const [enrolledIds, setEnrolledIds] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    try {
      const [all, mine] = await Promise.all([
        api.get('/courses'),
        api.get('/courses/enrolled')
      ]);
      setCourses(all.data);
      setEnrolledIds(mine.data.map(course => course.id));
    } catch (err) {
      console.error('Error loading courses:', err);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const toggleEnrolment = async (courseId, isEnrolled) => {
    setBusyId(courseId);
    try {
      if (isEnrolled) {
        await api.delete(`/courses/${courseId}/enrollment`);
        setEnrolledIds(prev => prev.filter(id => id !== courseId));
      } else {
        await api.post(`/courses/${courseId}/enrollment`);
        setEnrolledIds(prev => [...prev, courseId]);
      }
    } catch (err) {
      console.error('Could not change enrolment:', err);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="page">
      <Nav />

      <div className="page-body">
        <main className="courses-main">
          <h1 className="page-title">Courses</h1>

          {loading && <p className="muted">Loading…</p>}

          {!loading && courses.length === 0 && (
            <p className="muted">No courses yet.</p>
          )}

          <div className="course-grid">
            {courses.map(course => {
              const isEnrolled = enrolledIds.includes(course.id);

              return (
                <article key={course.id} className="course-card">
                  <Link to={`/courses/${course.id}`} className="course-card-main">
                    <h2>{course.title}</h2>
                    <p>{course.description}</p>
                  </Link>

                  <div className="course-card-foot">
                    {isEnrolled && <span className="pill">Enrolled</span>}
                    <button
                      className="btn-quiet btn-small"
                      disabled={busyId === course.id}
                      onClick={() => toggleEnrolment(course.id, isEnrolled)}
                    >
                      {isEnrolled ? 'Leave' : 'Enrol'}
                    </button>
                  </div>
                </article>
              );
            })}
          </div>
        </main>

        <aside className="assistant-panel">
          <DashboardAssistant />
        </aside>
      </div>
    </div>
  );
}

export default Courses;
