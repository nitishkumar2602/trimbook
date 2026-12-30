import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <header className="navbar">
      <div className="container nav-inner">
        <Link to="/" className="brand">
          ✂ Trim<span>Book</span>
        </Link>
        <nav className="nav-links">
          <NavLink to="/">Services</NavLink>
          {user && <NavLink to="/book">Book Now</NavLink>}
          {user && <NavLink to="/bookings">My Bookings</NavLink>}
          {(user?.role === 'BARBER' || user?.role === 'ADMIN') && (
            <NavLink to="/barber">Barber Desk</NavLink>
          )}
          {user?.role === 'ADMIN' && <NavLink to="/admin">Admin</NavLink>}
          {!user ? (
            <>
              <NavLink to="/login">Login</NavLink>
              <Link to="/register" className="btn btn-primary btn-sm">Sign Up</Link>
            </>
          ) : (
            <button onClick={handleLogout} className="btn btn-secondary btn-sm">
              Logout ({user.name.split(' ')[0]})
            </button>
          )}
        </nav>
      </div>
    </header>
  );
}
