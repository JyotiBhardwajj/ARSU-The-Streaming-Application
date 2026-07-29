import React from 'react';
import { BrowserRouter as Router, Route, Routes, Link, useNavigate } from 'react-router-dom';
import Register from './components/Register.jsx';
import Login from './components/Login.jsx';
import UploadVideo from './components/UploadVideo.jsx';
import VideoList from './components/VideoList.jsx';
import Dashboard from './components/Dashboard.jsx';
import { useUser } from './UserContext.jsx';

const Navigation = () => {
    const { user, setUser } = useUser();
    const navigate = useNavigate();

    const handleLogout = () => {
        setUser(null);
        navigate('/');
    };

    return (
        <header className="app-header">
            <Link to="/" className="header-brand">ARSU STREAM</Link>
            <nav className="header-nav">
                <Link to="/">Home</Link>
                {user ? (
                    <>
                        <Link to="/dashboard">Dashboard</Link>
                        <Link to="/videos">Videos</Link>
                        <Link to="/upload">Upload</Link>
                        <span style={{ color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
                            Hi, {user.username}
                        </span>
                        <button onClick={handleLogout} style={{ padding: '0.4rem 1rem', fontSize: '0.85rem' }}>
                            Logout
                        </button>
                    </>
                ) : (
                    <>
                        <Link to="/login">Login</Link>
                        <Link to="/register" style={{ color: 'var(--accent-color)', fontWeight: 'bold' }}>Register</Link>
                    </>
                )}
            </nav>
        </header>
    );
};

const Home = () => {
    const { user } = useUser();
    return (
        <div style={{ textAlign: 'center', padding: '4rem 1rem', maxWidth: '800px', margin: '0 auto' }}>
            <h1 style={{ fontSize: '3.5rem', marginBottom: '1.5rem', textShadow: '0 0 20px var(--accent-glow)' }}>
                Next-Gen Video Streaming
            </h1>
            <p style={{ fontSize: '1.2rem', color: 'var(--text-secondary)', marginBottom: '2.5rem' }}>
                Powered by HLS adaptive bitrate streaming, Spring Boot microservices, MongoDB, Redis, and real-time Kafka transcoding events.
            </p>
            <div>
                {user ? (
                    <Link to="/dashboard" className="btn" style={{ padding: '1rem 2.5rem', fontSize: '1.1rem' }}>
                        Go to Dashboard
                    </Link>
                ) : (
                    <div style={{ display: 'flex', gap: '1.5rem', justifyContent: 'center' }}>
                        <Link to="/login" className="btn" style={{ padding: '1rem 2.5rem', fontSize: '1.1rem' }}>
                            Sign In
                        </Link>
                        <Link to="/register" className="btn" style={{ padding: '1rem 2.5rem', fontSize: '1.1rem', background: 'var(--accent-color)', color: 'var(--bg-primary)' }}>
                            Get Started
                        </Link>
                    </div>
                )}
            </div>
        </div>
    );
};

const App = () => {
    return (
        <Router>
            <Navigation />
            <main className="main-content">
                <Routes>
                    <Route path="/" element={<Home />} />
                    <Route path="/register" element={<Register />} />
                    <Route path="/login" element={<Login />} />
                    <Route path="/upload" element={<UploadVideo />} />
                    <Route path="/videos" element={<VideoList />} />
                    <Route path="/dashboard" element={<Dashboard />} />
                </Routes>
            </main>
            <footer style={{ textAlign: 'center', padding: '2rem', borderTop: '1px solid var(--border-color)', marginTop: 'auto', fontSize: '0.85rem', color: 'var(--text-secondary)' }}>
                &copy; {new Date().getFullYear()} ARSU Streaming Inc. All rights reserved.
            </footer>
        </Router>
    );
};

export default App;
