import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useUser } from '../UserContext.jsx';

const Dashboard = () => {
    const { user } = useUser();
    const navigate = useNavigate();

    // Redirect to login if not authenticated
    React.useEffect(() => {
        if (!user) {
            navigate('/login');
        }
    }, [user, navigate]);

    if (!user) return null;

    return (
        <div style={{ maxWidth: '1000px', margin: '0 auto', width: '100%', padding: '2rem 1rem' }}>
            <div style={{ background: 'var(--bg-card)', border: '1px solid var(--border-color)', borderRadius: '16px', padding: '2rem', marginBottom: '2rem', boxShadow: 'var(--card-shadow)' }}>
                <h2>Dashboard Console</h2>
                <p style={{ color: 'var(--text-secondary)', marginTop: '0.5rem' }}>
                    Welcome back, <strong style={{ color: 'var(--accent-color)' }}>{user.username}</strong>. Manage your streaming preferences and media here.
                </p>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: '2rem' }}>
                <div style={{ background: 'var(--bg-card)', border: '1px solid var(--border-color)', borderRadius: '16px', padding: '2rem', display: 'flex', flexDirection: 'column', gap: '1rem', justifyContent: 'space-between', boxShadow: 'var(--card-shadow)' }}>
                    <div>
                        <h3>Publish Content</h3>
                        <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.5rem' }}>
                            Upload new videos and let our backend automatically process them into multiple HLS streaming formats (1080p, 720p, 480p, 240p).
                        </p>
                    </div>
                    <Link to="/upload" className="btn" style={{ background: 'var(--accent-color)', color: 'var(--bg-primary)' }}>
                        Upload Video
                    </Link>
                </div>

                <div style={{ background: 'var(--bg-card)', border: '1px solid var(--border-color)', borderRadius: '16px', padding: '2rem', display: 'flex', flexDirection: 'column', gap: '1rem', justifyContent: 'space-between', boxShadow: 'var(--card-shadow)' }}>
                    <div>
                        <h3>Browse Library</h3>
                        <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.5rem' }}>
                            Explore all uploaded videos on the platform. View live streams with adaptive qualities and interact with user comments.
                        </p>
                    </div>
                    <Link to="/videos" className="btn">
                        Watch Videos
                    </Link>
                </div>
            </div>
        </div>
    );
};

export default Dashboard;