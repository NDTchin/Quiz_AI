import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import styles from '../styles/UploadQuizPage.module.css';

const baseApi = process.env.REACT_APP_API_BACKEND || "http://localhost:8080";

const UploadQuizPage: React.FC = () => {
  const navigate = useNavigate();

  // --- State ---
  const [file, setFile] = useState<File | null>(null);
  const [uploadedFileName, setUploadedFileName] = useState('');
  const [numberOfQuestions, setNumberOfQuestions] = useState(10);
  const [difficulty, setDifficulty] = useState('medium');
  const [quizTitle, setQuizTitle] = useState('');
  const [quizDescription, setQuizDescription] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [showSuccessModal, setShowSuccessModal] = useState(false);
  const [savedQuizId, setSavedQuizId] = useState<string | null>(null);

  // --- Chọn file ---
  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files.length > 0) {
      const selectedFile = e.target.files[0];
      
      // Validate file type
      const validTypes = ['application/pdf', 'application/msword', 
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        'text/plain'];
      
      if (!validTypes.includes(selectedFile.type)) {
        setError("Vui lòng chọn file PDF, Word hoặc Text");
        return;
      }

      setFile(selectedFile);
      setUploadedFileName(selectedFile.name);
      setError(null);
    }
  };

  // --- Xóa file ---
  const handleRemoveFile = () => {
    setFile(null);
    setUploadedFileName('');
    setError(null);
  };

  // --- Tạo quiz gửi backend ---
  const handleCreateQuiz = async () => {
    if (!file) {
      setError("Vui lòng chọn file để upload");
      return;
    }

    if (!quizTitle.trim()) {
      setError("Vui lòng nhập tiêu đề quiz");
      return;
    }

    setLoading(true);
    setError(null);

    const token = localStorage.getItem('token');
    const headers = token ? { Authorization: `Bearer ${token}` } : {};

    const formData = new FormData();
    formData.append('file', file);
    formData.append('numberOfQuestions', numberOfQuestions.toString());
    formData.append('difficulty', difficulty);
    formData.append('quizTitle', quizTitle);
    formData.append('quizDescription', quizDescription);

    try {
      const response = await axios.post(`${baseApi}/api/files/upload`, formData, {
        headers: {
          ...headers,
          'Content-Type': 'multipart/form-data',
        },
      });

      if (response.data.success) {
        setSavedQuizId(response.data.data.quizId);
        setShowSuccessModal(true);
      } else {
        setError(response.data.error || 'Tạo quiz thất bại');
      }
    } catch (err: any) {
      setError(err.response?.data?.error || 'Có lỗi khi kết nối server');
    } finally {
      setLoading(false);
    }
  };

  // --- Vào chơi ---
  const handlePlayQuiz = () => {
    if (!savedQuizId) return;
    navigate(`/quiz/${savedQuizId}/join`);
  };

  const handleCloseModal = () => {
    setShowSuccessModal(false);
    setSavedQuizId(null);
    setFile(null);
    setUploadedFileName('');
    setQuizTitle('');
    setQuizDescription('');
    setNumberOfQuestions(10);
    setDifficulty('medium');
    setError(null);
  };

  // --- Render Success Modal ---
  const renderSuccessModal = () => {
    if (!showSuccessModal) return null;

    return (
      <div className={styles.modalOverlay}>
        <div className={styles.modal}>
          <div className={styles.modalHeader}>
            <div className={styles.successIcon}>✅</div>
            <h2>Quiz đã được tạo thành công!</h2>
            <p>File của bạn đã được upload và quiz đã được lưu vào hệ thống.</p>
          </div>

          <div className={styles.modalContent}>
            {/* Additional content can go here */}
          </div>

          <div className={styles.modalActions}>
            <button onClick={handlePlayQuiz} className={styles.playButton}>
              🎮 Vào chơi
            </button>
            <button onClick={handleCloseModal} className={styles.closeButton}>
              Thoát
            </button>
          </div>
        </div>
      </div>
    );
  };

  return (
    <div className={styles.container}>
      <div className={styles.contentWrapper}>
        <h2>📄 Upload File Tạo Quiz</h2>
        <p className={styles.subtitle}>Chọn file của bạn để AI tạo quiz tự động</p>

        {/* File Upload Section */}
        <div className={styles.fileUploadSection}>
          <div className={styles.fileInputWrapper}>
            <input 
              type="file" 
              id="fileInput"
              onChange={handleFileChange}
              accept=".pdf,.doc,.docx,.txt"
              disabled={loading}
            />
            <label htmlFor="fileInput" className={styles.fileInputLabel}>
              <span className={styles.fileIcon}>📁</span>
              <span>{file ? `File: ${uploadedFileName}` : 'Chọn file hoặc kéo thả'}</span>
            </label>
          </div>

          {file && (
            <div className={styles.fileStatusMessage}>
              <span>✓ {uploadedFileName}</span>
              <button 
                className={styles.removeFileBtn}
                onClick={handleRemoveFile}
                title="Xóa file"
              >
                ✕
              </button>
            </div>
          )}
        </div>

        {/* Form Sections */}
        {file && (
          <>
            {/* Title and Description */}
            <div className={styles.formSection}>
              <label>Tiêu đề Quiz *</label>
              <input
                type="text"
                value={quizTitle}
                onChange={e => setQuizTitle(e.target.value)}
                placeholder="Nhập tiêu đề quiz của bạn"
                disabled={loading}
              />
            </div>

            <div className={styles.formSection}>
              <label>Mô tả Quiz</label>
              <textarea
                value={quizDescription}
                onChange={e => setQuizDescription(e.target.value)}
                placeholder="Nhập mô tả quiz (không bắt buộc)"
                disabled={loading}
              />
            </div>

            {/* Info Grid - Number of Questions and Difficulty */}
            <div className={styles.infoGrid}>
              <div className={styles.formSection}>
                <label>Số câu hỏi</label>
                <input
                  type="number"
                  min={1}
                  max={100}
                  value={numberOfQuestions}
                  onChange={e => setNumberOfQuestions(Number(e.target.value))}
                  disabled={loading}
                />
              </div>

              <div className={styles.formSection}>
                <label>Độ khó</label>
                <select 
                  value={difficulty} 
                  onChange={e => setDifficulty(e.target.value)}
                  disabled={loading}
                >
                  <option value="easy">🟢 Dễ</option>
                  <option value="medium">🟡 Trung bình</option>
                  <option value="hard">🔴 Khó</option>
                </select>
              </div>
            </div>
          </>
        )}

        {/* Error Message */}
        {error && <div className={styles.error}>{error}</div>}

        {/* Action Buttons */}
        <div className={styles.actions}>
          {!file ? (
            <button 
              className={`${styles.uploadBtn}`}
              disabled={true}
              title="Vui lòng chọn file trước"
            >
              📤 Chọn File
            </button>
          ) : (
            <>
              <button 
                className={`${styles.createBtn}`}
                onClick={handleCreateQuiz} 
                disabled={loading || !quizTitle.trim()}
              >
                {loading ? '⏳ Đang tạo quiz...' : '⚡ Tạo Quiz'}
              </button>
              <button 
                className={`${styles.removeBtn}`}
                onClick={handleRemoveFile}
                disabled={loading}
              >
                🗑️ Xóa File
              </button>
            </>
          )}
        </div>
      </div>

      {/* Success Modal */}
      {renderSuccessModal()}
    </div>
  );
};

export default UploadQuizPage;