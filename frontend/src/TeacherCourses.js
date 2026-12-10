import React, { useState, useEffect, useCallback } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import Nav from './Nav';
import api from './api';

const EMPTY_SECTION = { id: null, title: '', content: '', orderIndex: '' };

/**
 * Where a teacher writes course material.
 *
 * Sections are authored as Markdown in a plain textarea with a live preview
 * beside it, so what the teacher sees while writing is what students will read.
 */
function TeacherCourses() {
  const [courses, setCourses] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [sections, setSections] = useState([]);
  const [courseForm, setCourseForm] = useState({ title: '', description: '' });
  const [sectionForm, setSectionForm] = useState(EMPTY_SECTION);
  const [status, setStatus] = useState('');
  const [saving, setSaving] = useState(false);

  const loadCourses = useCallback(async () => {
    try {
      const res = await api.get('/courses');
      setCourses(res.data);
    } catch (err) {
      console.error('Error loading courses:', err);
      setStatus('Could not load courses.');
    }
  }, []);

  useEffect(() => { loadCourses(); }, [loadCourses]);

  const loadSections = useCallback(async (courseId) => {
    try {
      const res = await api.get(`/courses/${courseId}/sections`);
      setSections(res.data);
    } catch (err) {
      console.error('Error loading sections:', err);
    }
  }, []);

  const selectCourse = (course) => {
    setSelectedId(course.id);
    setCourseForm({ title: course.title || '', description: course.description || '' });
    setSectionForm(EMPTY_SECTION);
    setStatus('');
    loadSections(course.id);
  };

  const startNewCourse = () => {
    setSelectedId(null);
    setSections([]);
    setCourseForm({ title: '', description: '' });
    setSectionForm(EMPTY_SECTION);
    setStatus('');
  };

  const saveCourse = async () => {
    setSaving(true);
    setStatus('');
    try {
      if (selectedId) {
        const res = await api.put(`/courses/${selectedId}`, courseForm);
        setStatus(`Saved "${res.data.title}".`);
      } else {
        const res = await api.post('/courses', courseForm);
        setSelectedId(res.data.id);
        setStatus(`Created "${res.data.title}".`);
      }
      await loadCourses();
    } catch (err) {
      setStatus(describeError(err, 'Could not save the course.'));
    } finally {
      setSaving(false);
    }
  };

  const deleteCourse = async () => {
    if (!selectedId) return;
    if (!window.confirm('Delete this course and all of its sections?')) return;

    try {
      await api.delete(`/courses/${selectedId}`);
      startNewCourse();
      await loadCourses();
      setStatus('Course deleted.');
    } catch (err) {
      setStatus(describeError(err, 'Could not delete the course.'));
    }
  };

  const saveSection = async () => {
    if (!selectedId) {
      setStatus('Save the course first, then add sections to it.');
      return;
    }

    setSaving(true);
    setStatus('');

    const body = {
      title: sectionForm.title,
      content: sectionForm.content,
      orderIndex: sectionForm.orderIndex === '' ? null : Number(sectionForm.orderIndex)
    };

    try {
      if (sectionForm.id) {
        await api.put(`/courses/${selectedId}/sections/${sectionForm.id}`, body);
        setStatus('Section updated.');
      } else {
        await api.post(`/courses/${selectedId}/sections`, body);
        setStatus('Section added.');
      }
      setSectionForm(EMPTY_SECTION);
      await loadSections(selectedId);
    } catch (err) {
      setStatus(describeError(err, 'Could not save the section.'));
    } finally {
      setSaving(false);
    }
  };

  const deleteSection = async (sectionId) => {
    if (!window.confirm('Delete this section?')) return;

    try {
      await api.delete(`/courses/${selectedId}/sections/${sectionId}`);
      if (sectionForm.id === sectionId) setSectionForm(EMPTY_SECTION);
      await loadSections(selectedId);
      setStatus('Section deleted.');
    } catch (err) {
      setStatus(describeError(err, 'Could not delete the section.'));
    }
  };

  /**
   * Loads a Markdown file straight into the editor. The file is read in the
   * browser — nothing is uploaded — so this needs no endpoint and no storage.
   */
  const handleFile = (event) => {
    const file = event.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();

    reader.onload = () => {
      const text = String(reader.result);
      const nameWithoutExtension = file.name.replace(/\.[^.]+$/, '');

      setSectionForm(prev => ({
        ...prev,
        content: text,
        title: prev.title || nameWithoutExtension
      }));
      setStatus(`Loaded ${file.name}. Review it, then save.`);
    };

    reader.onerror = () => setStatus(`Could not read ${file.name}.`);
    reader.readAsText(file);

    // Let the same file be picked again after an edit.
    event.target.value = '';
  };

  return (
    <div className="page">
      <Nav />

      <div className="page-body">
        <nav className="section-nav">
          <h3>Your courses</h3>

          <ul>
            {courses.map(course => (
              <li key={course.id}>
                <button
                  className={`section-item ${course.id === selectedId ? 'section-item-active' : ''}`}
                  onClick={() => selectCourse(course)}
                >
                  {course.title}
                </button>
              </li>
            ))}
          </ul>

          <button className="btn-quiet full" onClick={startNewCourse}>+ New course</button>
        </nav>

        <main className="teach-main">
          {status && <p className="notice notice-warn">{status}</p>}

          <section className="editor-block">
            <h2 className="editor-heading">{selectedId ? 'Edit course' : 'New course'}</h2>

            <label className="field">
              <span>Title</span>
              <input
                value={courseForm.title}
                onChange={e => setCourseForm({ ...courseForm, title: e.target.value })}
                placeholder="Discrete Mathematics"
              />
            </label>

            <label className="field">
              <span>Description</span>
              <input
                value={courseForm.description}
                onChange={e => setCourseForm({ ...courseForm, description: e.target.value })}
                placeholder="Sets, logic and functions"
              />
            </label>

            <div className="editor-actions">
              <button onClick={saveCourse} disabled={saving}>
                {selectedId ? 'Save course' : 'Create course'}
              </button>
              {selectedId && (
                <button className="btn-danger" onClick={deleteCourse}>Delete course</button>
              )}
            </div>
          </section>

          {selectedId && (
            <>
              <section className="editor-block">
                <h2 className="editor-heading">Sections</h2>

                {sections.length === 0 && <p className="muted small">No sections yet.</p>}

                <ul className="section-admin-list">
                  {sections.map(section => (
                    <li key={section.id}>
                      <span className="section-admin-title">
                        {section.orderIndex}. {section.title}
                      </span>
                      <span className="section-admin-actions">
                        <button
                          className="btn-quiet btn-small"
                          onClick={() => setSectionForm({
                            id: section.id,
                            title: section.title || '',
                            content: section.content || '',
                            orderIndex: section.orderIndex ?? ''
                          })}
                        >
                          Edit
                        </button>
                        <button
                          className="btn-quiet btn-small"
                          onClick={() => deleteSection(section.id)}
                        >
                          Delete
                        </button>
                      </span>
                    </li>
                  ))}
                </ul>
              </section>

              <section className="editor-block">
                <h2 className="editor-heading">
                  {sectionForm.id ? 'Edit section' : 'Add a section'}
                </h2>

                <div className="field-row">
                  <label className="field grow">
                    <span>Title</span>
                    <input
                      value={sectionForm.title}
                      onChange={e => setSectionForm({ ...sectionForm, title: e.target.value })}
                      placeholder="Functions"
                    />
                  </label>

                  <label className="field narrow">
                    <span>Order</span>
                    <input
                      type="number"
                      min="0"
                      value={sectionForm.orderIndex}
                      onChange={e => setSectionForm({ ...sectionForm, orderIndex: e.target.value })}
                      placeholder="auto"
                    />
                  </label>
                </div>

                <div className="upload-row">
                  <input type="file" accept=".md,.markdown,.txt" onChange={handleFile} />
                  <span className="upload-hint">
                    or paste the lesson below — Markdown, .md or .txt
                  </span>
                </div>

                <div className="editor-split">
                  <label className="field">
                    <span>Lesson notes (Markdown)</span>
                    <textarea
                      value={sectionForm.content}
                      onChange={e => setSectionForm({ ...sectionForm, content: e.target.value })}
                      placeholder={'# Heading\n\nSome **bold** text and a list:\n\n- one\n- two'}
                    />
                  </label>

                  <div className="field">
                    <span>Preview</span>
                    <div className="preview lesson">
                      {sectionForm.content
                        ? <ReactMarkdown remarkPlugins={[remarkGfm]}>{sectionForm.content}</ReactMarkdown>
                        : <p className="muted small">Nothing to preview yet.</p>}
                    </div>
                  </div>
                </div>

                <div className="editor-actions">
                  <button onClick={saveSection} disabled={saving}>
                    {sectionForm.id ? 'Save section' : 'Add section'}
                  </button>
                  {sectionForm.id && (
                    <button className="btn-quiet" onClick={() => setSectionForm(EMPTY_SECTION)}>
                      Cancel
                    </button>
                  )}
                </div>
              </section>
            </>
          )}
        </main>
      </div>
    </div>
  );
}

/** Turns an axios failure into something a teacher can act on. */
function describeError(err, fallback) {
  const status = err?.response?.status;
  const data = err?.response?.data;

  if (status === 403) return 'Your account is not allowed to edit course material.';
  if (status === 400 && data && typeof data === 'object') {
    return Object.values(data).join(' ');
  }
  if (typeof data === 'string' && data) return data;

  console.error(err);
  return fallback;
}

export default TeacherCourses;
