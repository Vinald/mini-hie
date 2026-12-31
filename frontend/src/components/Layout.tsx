import type { MouseEvent } from "react";
import { Outlet, useNavigate } from "react-router-dom";
import { Header, HeaderName, HeaderNavigation, HeaderMenuItem, HeaderGlobalBar, Content, Theme } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";

export function Layout() {
  const { session, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate("/login");
  }

  // HeaderMenuItem renders as an anchor - intercept the default navigation
  // so React Router handles it client-side instead of a full page reload.
  function go(event: MouseEvent, path: string) {
    event.preventDefault();
    navigate(path);
  }

  return (
    <Theme theme="g100" className="mini-hie-theme">
      <Header aria-label="mini-hie, Mini Health Information Exchange">
        <HeaderName href="#" prefix="" onClick={(e) => go(e, "/patients")}>
          mini-hie
        </HeaderName>
        <HeaderNavigation aria-label="mini-hie">
          <HeaderMenuItem href="#" onClick={(e) => go(e, "/patients")}>
            Patients
          </HeaderMenuItem>
          <HeaderMenuItem href="#" onClick={(e) => go(e, "/patients/new")}>
            Register patient
          </HeaderMenuItem>
          {session?.role !== "CLINICIAN" && (
            <>
              <HeaderMenuItem href="#" onClick={(e) => go(e, "/match-queue")}>
                Match review
              </HeaderMenuItem>
              <HeaderMenuItem href="#" onClick={(e) => go(e, "/reports")}>
                Reports
              </HeaderMenuItem>
              <HeaderMenuItem href="#" onClick={(e) => go(e, "/sync-conflicts")}>
                Sync conflicts
              </HeaderMenuItem>
              <HeaderMenuItem href="#" onClick={(e) => go(e, "/audit-log")}>
                Audit log
              </HeaderMenuItem>
              {session?.role === "ADMIN" && (
                <HeaderMenuItem href="#" onClick={(e) => go(e, "/users")}>
                  Users
                </HeaderMenuItem>
              )}
            </>
          )}
        </HeaderNavigation>
        <HeaderGlobalBar>
          {session && (
            <div className="mini-hie-session-info">
              <span>
                {session.username} · {session.role}
              </span>
              <button className="cds--btn cds--btn--ghost cds--btn--sm" onClick={handleLogout}>
                Log out
              </button>
            </div>
          )}
        </HeaderGlobalBar>
      </Header>
      <Content className="mini-hie-content">
        <Outlet />
      </Content>
    </Theme>
  );
}
