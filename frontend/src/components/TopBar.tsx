import { useNavigate } from "react-router-dom";
import { roleLabel } from "../constants/roles";
import { useAuth } from "../context/AuthContext";
import { LogoutIcon } from "./icons";
import { NotificationBell } from "./NotificationBell";
import { ThemeToggle } from "./ThemeToggle";
import { initials } from "../utils/initials";

export function TopBar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  function handleSignOut() {
    logout();
    navigate("/login");
  }

  if (!user) return null;

  return (
    <div className="topbar">
      <div className="topbar-identity">
        <span className="avatar">{initials(user.firstName, user.lastName)}</span>
        <div>
          <div className="topbar-name">
            {user.firstName} {user.lastName}
          </div>
          <div className="topbar-role">{roleLabel(user)}</div>
        </div>
      </div>
      <div className="topbar-actions">
        <ThemeToggle />
        <NotificationBell />
        <button type="button" className="secondary small" onClick={handleSignOut}>
          <LogoutIcon width={15} height={15} /> Sign out
        </button>
      </div>
    </div>
  );
}
