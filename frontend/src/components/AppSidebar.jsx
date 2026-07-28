import { useEffect, useState } from "react";
import { NavLink } from "react-router-dom";

const NAV_ITEMS = [
  { to: "/dashboard", icon: "🏠", label: "Dashboard" },
  { to: "/compare", icon: "🔍", label: "Compare" },
  { to: "/settings", icon: "⚙", label: "Settings" },
  { to: "/profile", icon: "👤", label: "Profile" },
];

export default function AppSidebar({ onLogout }) {
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem("navCollapsed") === "true");

  useEffect(() => {
    localStorage.setItem("navCollapsed", String(collapsed));
  }, [collapsed]);

  return (
    <nav className={`app-sidebar${collapsed ? " collapsed" : ""}`}>
      <div className="app-sidebar-brand">{collapsed ? "PD" : "Plagiarism Detector"}</div>

      <div className="app-sidebar-nav">
        {NAV_ITEMS.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }) => `app-sidebar-link${isActive ? " active" : ""}`}
            title={item.label}
          >
            <span className="app-sidebar-icon">{item.icon}</span>
            {!collapsed && <span>{item.label}</span>}
          </NavLink>
        ))}
      </div>

      <div className="app-sidebar-footer">
        <button className="app-sidebar-link app-sidebar-logout" onClick={onLogout} title="Log out">
          <span className="app-sidebar-icon">⎋</span>
          {!collapsed && <span>Log out</span>}
        </button>
        <button
          className="app-sidebar-collapse"
          onClick={() => setCollapsed((c) => !c)}
          title={collapsed ? "Expand" : "Collapse"}
        >
          {collapsed ? "»" : "«"}
        </button>
      </div>
    </nav>
  );
}
