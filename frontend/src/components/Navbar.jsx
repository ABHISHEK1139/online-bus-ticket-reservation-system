import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

export default function Navbar() {
  const { user, logout, isAdmin } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <header className="navbar">
      <Link to="/" className="brand">
        KL Bus Reservation
      </Link>
      <nav className="nav-links">
        <NavLink to="/" end>
          Search
        </NavLink>
        {user && <NavLink to="/my-bookings">My Bookings</NavLink>}
        {user && <NavLink to="/profile">Profile</NavLink>}
        {isAdmin && <NavLink to="/admin">Admin</NavLink>}
      </nav>
      <div className="nav-user">
        {user ? (
          <>
            <span className="user-name">
              {user.name}
              {isAdmin && <span className="badge badge-admin">ADMIN</span>}
            </span>
            <button type="button" className="btn btn-ghost" onClick={handleLogout}>
              Logout
            </button>
          </>
        ) : (
          <>
            <Link to="/login" className="btn btn-ghost">
              Login
            </Link>
            <Link to="/register" className="btn btn-primary">
              Register
            </Link>
          </>
        )}
      </div>
    </header>
  );
}
