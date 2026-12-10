import React, { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import Nav from './Nav';
import SectionAssistant from './SectionAssistant';
import api from './api';

function CoursePage() {
  const { courseId } = useParams();
  const [course, setCourse] = useState(null);
  const [sections, setSections] = useState([]);
  const [activeSection, setActiveSection] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);

    Promise.all([
      api.get(`/courses/${courseId}`),
      api.get(`/courses/${courseId}/sections`)
    ])
      .then(([courseRes, sectionsRes]) => {
        setCourse(courseRes.data);
        setSections(sectionsRes.data);
        setActiveSection(sectionsRes.data.length > 0 ? sectionsRes.data[0] : null);
      })
      .catch(err => {
        console.error('Error loading course:', err);
        setError('This course could not be loaded.');
      })
      .finally(() => setLoading(false));
  }, [courseId]);

  if (loading) {
    return (
      <div className="page">
        <Nav />
        <div className="page-body"><p className="muted pad">Loading…</p></div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="page">
        <Nav />
        <div className="page-body">
          <div className="pad">
            <p className="muted">{error}</p>
            <Link to="/courses" className="topbar-link">Back to courses</Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="page">
      <Nav />

      <div className="page-body">
        <nav className="section-nav">
          <h3>{course ? course.title : 'Sections'}</h3>

          {sections.length === 0 && <p className="muted small">No sections yet.</p>}

          <ul>
            {sections.map(section => (
              <li key={section.id}>
                <button
                  className={`section-item ${section.id === activeSection?.id ? 'section-item-active' : ''}`}
                  onClick={() => setActiveSection(section)}
                >
                  {section.title}
                </button>
              </li>
            ))}
          </ul>
        </nav>

        <main className="section-content">
          {activeSection ? (
            <article className="lesson">
              <ReactMarkdown remarkPlugins={[remarkGfm]}>{activeSection.content}</ReactMarkdown>
            </article>
          ) : (
            <p className="muted">This course has no sections yet.</p>
          )}
        </main>

        {/* The assistant only exists where there is material for it to read. */}
        <aside className="assistant-panel">
          {activeSection && <SectionAssistant sectionId={activeSection.id} />}
        </aside>
      </div>
    </div>
  );
}

export default CoursePage;
