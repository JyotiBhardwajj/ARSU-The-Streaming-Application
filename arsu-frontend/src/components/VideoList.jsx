import React, { useState, useEffect } from 'react';
import axios from 'axios';
import './VideoList.css';
import VideoPlayer from './VideoPlayer.jsx';
import { useUser } from '../UserContext.jsx';

const VideoList = () => {
    const { user } = useUser();
    const [videos, setVideos] = useState([]);
    const [activeVideo, setActiveVideo] = useState(null);
    const [comments, setComments] = useState([]);
    const [newComment, setNewComment] = useState('');
    const [selectedQuality, setSelectedQuality] = useState('720p');
    const [loadingVideos, setLoadingVideos] = useState(true);
    const [loadingComments, setLoadingComments] = useState(false);
    const [submittingComment, setSubmittingComment] = useState(false);
    const [error, setError] = useState(null);

    // Fetch videos list
    useEffect(() => {
        const fetchVideos = async () => {
            try {
                const response = await axios.get('/api/videos/all');
                if (Array.isArray(response.data)) {
                    const normalized = response.data.map(v => ({
                        ...v,
                        id: v.id || v._id
                    }));
                    setVideos(normalized);
                    if (normalized.length > 0) {
                        setActiveVideo(normalized[0]);
                    }
                }
            } catch (err) {
                console.error('Error fetching videos:', err);
                setError('Failed to load videos. Please try again later.');
            } finally {
                setLoadingVideos(false);
            }
        };
        fetchVideos();
    }, []);

    // Fetch comments whenever active video changes
    useEffect(() => {
        if (!activeVideo) return;

        const fetchComments = async () => {
            setLoadingComments(true);
            try {
                const response = await axios.get(`/api/comments/video/${activeVideo.id}`);
                if (Array.isArray(response.data)) {
                    setComments(response.data);
                } else {
                    setComments([]);
                }
            } catch (err) {
                console.error('Error fetching comments:', err);
                setComments([]);
            } finally {
                setLoadingComments(false);
            }
        };

        fetchComments();
    }, [activeVideo]);

    const handleAddComment = async (e) => {
        e.preventDefault();
        if (!newComment.trim() || !activeVideo) return;

        setSubmittingComment(true);
        try {
            const commentPayload = {
                videoId: activeVideo.id,
                userId: user?.username || 'Anonymous',
                comment: newComment
            };
            const response = await axios.post('/api/comments/add', commentPayload);
            setComments(prev => [response.data, ...prev]);
            setNewComment('');
        } catch (err) {
            console.error('Error posting comment:', err);
            alert('Failed to post comment. Please try again.');
        } finally {
            setSubmittingComment(false);
        }
    };

    const handleQualityChange = (e) => {
        setSelectedQuality(e.target.value);
    };

    const getStreamUrl = (video) => {
        if (!video) return '';
        return `/api/videos/stream/${video.id}?quality=${selectedQuality}`;
    };

    if (loadingVideos) {
        return (
            <div style={{ textAlign: 'center', padding: '4rem 1rem' }}>
                <h3 style={{ color: 'var(--accent-color)' }}>Loading ARSU Library...</h3>
            </div>
        );
    }

    if (error) {
        return (
            <div style={{ maxWidth: '600px', margin: '2rem auto', textAlign: 'center' }}>
                <div className="alert alert-error">{error}</div>
            </div>
        );
    }

    if (videos.length === 0) {
        return (
            <div style={{ textAlign: 'center', padding: '4rem 1rem' }}>
                <h2>No videos uploaded yet</h2>
                <p style={{ color: 'var(--text-secondary)', marginTop: '0.5rem' }}>Be the first to publish a HLS video stream.</p>
            </div>
        );
    }

    return (
        <div className="video-page-layout">
            {/* Left Side: Active Player & Details & Comments */}
            {activeVideo && (
                <div className="active-video-container">
                    {/* HLS Player Container */}
                    <div style={{ position: 'relative', width: '100%', background: '#000', borderRadius: '12px', overflow: 'hidden' }}>
                        <VideoPlayer key={`${activeVideo.id}-${selectedQuality}`} src={getStreamUrl(activeVideo)} />
                    </div>

                    {/* Details and Quality Controls */}
                    <div className="active-video-details">
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '1rem' }}>
                            <h2 style={{ fontSize: '1.5rem' }}>{activeVideo.title}</h2>
                            
                            {/* Quality selection dropdown */}
                            <div className="quality-bar" style={{ margin: 0 }}>
                                <label htmlFor="quality" style={{ fontSize: '0.85rem', color: 'var(--text-secondary)' }}>Stream Quality:</label>
                                <select id="quality" value={selectedQuality} onChange={handleQualityChange} style={{ padding: '0.25rem 0.5rem', width: 'auto', background: 'var(--bg-secondary)', border: '1px solid var(--border-color)', borderRadius: '4px', color: '#fff' }}>
                                    <option value="240p">240p</option>
                                    <option value="480p">480p</option>
                                    <option value="720p">720p</option>
                                    <option value="1080p">1080p</option>
                                </select>
                            </div>
                        </div>
                        <p style={{ color: 'var(--text-secondary)', fontSize: '0.95rem', marginTop: '0.5rem' }}>
                            {activeVideo.description}
                        </p>
                    </div>

                    {/* Interactive Comments Panel */}
                    <div className="comments-container">
                        <h3>Comments ({comments.length})</h3>

                        {/* Comment creation form */}
                        <form onSubmit={handleAddComment} className="comment-form">
                            <input
                                type="text"
                                placeholder={user ? "Write a public comment..." : "Sign in to join the conversation..."}
                                value={newComment}
                                onChange={(e) => setNewComment(e.target.value)}
                                disabled={!user || submittingComment}
                            />
                            <button type="submit" disabled={!user || submittingComment || !newComment.trim()}>
                                {submittingComment ? 'Posting...' : 'Comment'}
                            </button>
                        </form>

                        {/* Comments feed */}
                        {loadingComments ? (
                            <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem' }}>Loading discussion...</p>
                        ) : comments.length === 0 ? (
                            <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', fontStyle: 'italic' }}>
                                No comments yet. Be the first to share your thoughts!
                            </p>
                        ) : (
                            <div className="comments-list">
                                {comments.map((comment, index) => (
                                    <div key={comment.id || index} className="comment-card">
                                        <div className="comment-avatar">
                                            {(comment.userId || 'A').charAt(0).toUpperCase()}
                                        </div>
                                        <div className="comment-content">
                                            <div>
                                                <span className="comment-user">{comment.userId}</span>
                                                <span className="comment-date">
                                                    {comment.createdAt ? new Date(comment.createdAt).toLocaleDateString() : 'Just now'}
                                                </span>
                                            </div>
                                            <p className="comment-text">{comment.comment}</p>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>
                </div>
            )}

            {/* Right Side: Sidebar Library list */}
            <div className="video-sidebar">
                <h3 className="sidebar-title">Up Next</h3>
                <div className="video-grid-list">
                    {videos.map(v => (
                        <div
                            key={v.id}
                            className={`sidebar-video-card ${activeVideo?.id === v.id ? 'active' : ''}`}
                            onClick={() => setActiveVideo(v)}
                        >
                            <h4 style={{ fontSize: '1rem', color: activeVideo?.id === v.id ? 'var(--accent-color)' : '#fff' }}>
                                {v.title}
                            </h4>
                            <p style={{ color: 'var(--text-secondary)', fontSize: '0.85rem', overflow: 'hidden', textOverflow: 'ellipsis', display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical' }}>
                                {v.description}
                            </p>
                        </div>
                    ))}
                </div>
            </div>
        </div>
    );
};

export default VideoList;