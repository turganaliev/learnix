import React, { useState, useEffect } from 'react';
import { useParams } from 'react-router-dom';
import ReactMarkdown from 'react-markdown';
import api from './api';
import SectionAssistant from './SectionAssistant';
import remarkGfm from 'remark-gfm';

function CoursePage() {
  const { courseId } = useParams();
  const [sections, setSections] = useState([]);
  const [activeSection, setActiveSection] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get(`/courses/${courseId}/sections`)
      .then(res => {
        setSections(res.data);
        if (res.data.length > 0) setActiveSection(res.data[0]);
      })
      .catch(err => console.error('Error loading sections:', err))
      .finally(() => setLoading(false));
  }, [courseId]);

  if (loading) return <p>Loading…</p>;

  return (
    <div className="course-layout">
      <nav className="section-nav">
        <h3>Sections</h3>
        <ul>
          {sections.map(section => (
            <li key={section.id}>
              <button
                className={section.id === activeSection?.id ? 'section-item-active' : ''}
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
            <ReactMarkdown remarkPlugins={[remarkGfm]}>{activeSection.content}</ReactMarkdown>
        ) : (
          <p>This course has no sections yet.</p>
        )}
      </main>

      <aside className="assistant-panel">
        {activeSection && <SectionAssistant sectionId={activeSection.id} />}
      </aside>
    </div>
  );
}

export default CoursePage;