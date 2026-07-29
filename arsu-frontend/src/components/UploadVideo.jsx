import React, { useState } from 'react';
import axios from 'axios';
import { Link } from 'react-router-dom';

const UploadVideo = () => {
    const [title, setTitle] = useState('');
    const [description, setDescription] = useState('');
    const [file, setFile] = useState(null);
    const [uploading, setUploading] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState(false);

    const handleUpload = async (e) => {
        e.preventDefault();
        if (!title || !description || !file) {
            setError('Please fill in all fields and select a file');
            return;
        }

        setError('');
        setUploading(true);

        const formData = new FormData();
        formData.append('title', title);
        formData.append('description', description);
        formData.append('file', file);

        try {
            await axios.post('/api/videos/upload', formData, {
                headers: {
                    'Content-Type': 'multipart/form-tdata'
                }
            });
            setSuccess(true);
            setTitle('');
            setDescription('');
            setFile(null);
        } catch (err) {
            console.error('Error uploading video:', err);
            setError(err.response?.data?.message || 'Failed to upload video. Ensure file size does not exceed limits.');
        } finally {
            setUploading(false);
        }
    };

    return (
        <div style={{ display: 'flex', justifyContent: 'center', padding: '2rem 1rem' }}>
            <div className="auth-card" style={{ maxWidth: '600px' }}>
                <h2 style={{ textAlign: 'center', marginBottom: '0.5rem' }}>Upload Video</h2>
                <p style={{ textAlign: 'center', color: 'var(--text-secondary)', fontSize: '0.9rem', marginBottom: '1.5rem' }}>
                    Publish HLS transcoded videos to the platform
                </p>

                {error && <div className="alert alert-error">{error}</div>}
                {success && (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
                        <div className="alert alert-success">Video uploaded successfully! Transcoding has started in the background.</div>
                        <div style={{ display: 'flex', gap: '1rem', justifyContent: 'center' }}>
                            <button onClick={() => setSuccess(false)}>Upload Another</button>
                            <Link to="/videos" className="btn" style={{ background: 'var(--accent-color)', color: 'var(--bg-primary)' }}>
                                View Videos
                            </Link>
                        </div>
                    </div>
                )}

                {!success && (
                    <form onSubmit={handleUpload} style={{ display: 'flex', flexDirection: 'column', gap: '1.2rem' }}>
                        <div className="form-group">
                            <label htmlFor="video-title">Video Title</label>
                            <input
                                id="video-title"
                                type="text"
                                placeholder="Enter title"
                                value={title}
                                onChange={(e) => setTitle(e.target.value)}
                                disabled={uploading}
                            />
                        </div>

                        <div className="form-group">
                            <label htmlFor="video-description">Description</label>
                            <textarea
                                id="video-description"
                                placeholder="Provide description"
                                value={description}
                                onChange={(e) => setDescription(e.target.value)}
                                disabled={uploading}
                                rows="3"
                                style={{ resize: 'vertical' }}
                            />
                        </div>

                        <div className="form-group">
                            <label htmlFor="video-file">Video File</label>
                            <input
                                id="video-file"
                                type="file"
                                accept="video/*"
                                onChange={(e) => setFile(e.target.files[0])}
                                disabled={uploading}
                                style={{ padding: '0.5rem' }}
                            />
                        </div>

                        <button type="submit" disabled={uploading} style={{ marginTop: '0.5rem' }}>
                            {uploading ? 'Uploading & Processing...' : 'Start Upload'}
                        </button>
                    </form>
                )}
            </div>
        </div>
    );
};

export default UploadVideo;
