import { useState } from "react";
import { NavLink } from "react-router-dom";
import { isStaff, roleLabel } from "../constants/roles";
import { useAuth } from "../context/AuthContext";
import frisLogoWhite from "../assets/fris-logo-white.png";
import {
  ActionsIcon,
  BenchmarkIcon,
  BoardIcon,
  DashboardIcon,
  DirectorsIcon,
  EvaluationsIcon,
  KeyIcon,
  MyEvaluationsIcon,
  PanelIcon,
  ReportIcon,
  SkillsIcon,
} from "./icons";
import { initials } from "../utils/initials";

const COLLAPSED_STORAGE_KEY = "be-gems:sidebar-collapsed";

export function Sidebar() {
  const { user } = useAuth();
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem(COLLAPSED_STORAGE_KEY) === "true");

  function toggleCollapsed() {
    setCollapsed((current) => {
      const next = !current;
      localStorage.setItem(COLLAPSED_STORAGE_KEY, String(next));
      return next;
    });
  }

  return (
    <nav className={collapsed ? "sidebar sidebar-collapsed" : "sidebar"}>
      <button
        type="button"
        className="sidebar-collapse-toggle"
        onClick={toggleCollapsed}
        aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
        title={collapsed ? "Expand sidebar" : "Collapse sidebar"}
      >
        <PanelIcon width={15} height={15} />
      </button>
      <div className="sidebar-brand">
        <img src={frisLogoWhite} alt="First Registrars" className="sidebar-brand-logo" />
        <div className="sidebar-product-name">BE-GEMS</div>
        <div className="sidebar-product-tagline">Governance Effectiveness</div>
      </div>
      <div className="sidebar-org">{user?.organizationName}</div>
      <ul className="sidebar-links">
        <li>
          <NavLink to="/dashboard" title="Dashboard">
            <DashboardIcon /> <span className="sidebar-link-label">Dashboard</span>
          </NavLink>
        </li>
        <li>
          <NavLink to="/board-setup" title="Board Setup">
            <BoardIcon /> <span className="sidebar-link-label">Board Setup</span>
          </NavLink>
        </li>
        {isStaff(user) && (
          <li>
            <NavLink to="/skills-matrix" title="Skills Matrix">
              <SkillsIcon /> <span className="sidebar-link-label">Skills Matrix</span>
            </NavLink>
          </li>
        )}
        <li>
          <NavLink to="/evaluations" title="Evaluations">
            <EvaluationsIcon /> <span className="sidebar-link-label">Evaluations</span>
          </NavLink>
        </li>
        <li>
          <NavLink to="/my-evaluations" title="My Evaluations">
            <MyEvaluationsIcon /> <span className="sidebar-link-label">My Evaluations</span>
          </NavLink>
        </li>
        {user?.role === "DIRECTOR" && (
          <li>
            <NavLink to="/board-reports" title="Board Reports">
              <ReportIcon /> <span className="sidebar-link-label">Board Reports</span>
            </NavLink>
          </li>
        )}
        <li>
          <NavLink to="/actions" title="Action Register">
            <ActionsIcon /> <span className="sidebar-link-label">Action Register</span>
          </NavLink>
        </li>
        {isStaff(user) && (
          <li>
            <NavLink to="/benchmarks" title="Benchmarks">
              <BenchmarkIcon /> <span className="sidebar-link-label">Benchmarks</span>
            </NavLink>
          </li>
        )}
        {user?.role === "ORG_ADMIN" && (
          <li>
            <NavLink to="/users" title="Users">
              <DirectorsIcon /> <span className="sidebar-link-label">Users</span>
            </NavLink>
          </li>
        )}
        <li>
          <NavLink to="/account" title="My Account">
            <KeyIcon /> <span className="sidebar-link-label">My Account</span>
          </NavLink>
        </li>
      </ul>
      {user && (
        <div className="sidebar-user">
          <span className="avatar">{initials(user.firstName, user.lastName)}</span>
          <div className="sidebar-user-info">
            <div className="sidebar-user-name">
              {user.firstName} {user.lastName}
            </div>
            <div className="sidebar-user-role">{roleLabel(user)}</div>
          </div>
        </div>
      )}
      <div className="sidebar-footer">First Registrars &amp; Investor Services</div>
    </nav>
  );
}
