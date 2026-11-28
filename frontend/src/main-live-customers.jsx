import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { LayoutDashboard, Users, FileText, Gauge, ShieldCheck, History, Settings, Search, Bell, ChevronDown, ArrowUpRight, ArrowDownRight, CircleCheck, Clock3, XCircle, Plus, MoreHorizontal, Menu, Sparkles, Wallet, Activity, SlidersHorizontal, LogOut, LockKeyhole, X } from 'lucide-react';

import { authApi, customerApi, getToken, setToken } from './api';
import './styles.css';

const nav = [
  { label: 'Overview', icon: LayoutDashboard },
  { label: 'Customers', icon: Users },
  { label: 'Loan Applications', icon: FileText },
  { label: 'Credit Scoring', icon: Gauge },
  { label: 'Eligibility Decisions', icon: ShieldCheck },
  { label: 'Decision History', icon: History },
];

const applications = [
  {
    id: 'LN-2026-0081',
    customer: 'Aarav Sharma',
    initials: 'AS',
    amount: '₹8,00,000',
    purpose: 'Home renovation',
    score: 782,
    status: 'Approved',
    date: 'Nov 28, 2026'
  },
  {
    id: 'LN-2026-0080',
    customer: 'Priya Deshmukh',
    initials: 'PD',
    amount: '₹4,50,000',
    purpose: 'Personal loan',
    score: 691,
    status: 'Review',
    date: 'Nov 28, 2026'
  },
  {
    id: 'LN-2026-0079',
    customer: 'Rohan Patil',
    initials: 'RP',
    amount: '₹12,00,000',
    purpose: 'Vehicle purchase',
    score: 608,
    status: 'Pending',
    date: 'Nov 27, 2026'
  },
  {
    id: 'LN-2026-0078',
    customer: 'Neha Kulkarni',
    initials: 'NK',
    amount: '₹2,00,000',
    purpose: 'Education',
    score: 824,
    status: 'Approved',
    date: 'Nov 27, 2026'
  },
  {
    id: 'LN-2026-0077',
    customer: 'Vikram Joshi',
    initials: 'VJ',
    amount: '₹6,00,000',
    purpose: 'Debt consolidation',
    score: 574,
    status: 'Rejected',
    date: 'Nov 26, 2026'
  },
];

const chartBars = [38, 54, 45, 66, 52, 74, 61, 82, 58, 70, 89, 77];

function App() {
  const [token, setAuthToken] = useState(getToken());

  const [user, setUser] = useState(() => ({
    email: localStorage.getItem('loanengine_email') || '',
    role: localStorage.getItem('loanengine_role') || ''
  }));

  const [active, setActive] = useState('Overview');
  const [mobile, setMobile] = useState(false);
  const [query, setQuery] = useState('');
  const [customers, setCustomers] = useState([]);
  const [customersLoading, setCustomersLoading] = useState(false);
  const [customersError, setCustomersError] = useState('');

  useEffect(() => {
    if (active !== 'Customers' || !token) return;

    setCustomersLoading(true);
    setCustomersError('');
    customerApi.getAll()
      .then(data => setCustomers(Array.isArray(data) ? data : []))
      .catch(error => setCustomersError(error.message || 'Unable to load customers.'))
      .finally(() => setCustomersLoading(false));
  }, [active, token]);

  const filtered = applications.filter(a =>
    `${a.customer} ${a.id} ${a.purpose}`
      .toLowerCase()
      .includes(query.toLowerCase())
  );

  if (!token) {
    return (
      <AuthScreen
        onAuthenticated={(response) => {
          setToken(response.accessToken);
          setAuthToken(response.accessToken);

          setUser({
            email: response.email,
            role: response.role
          });

          localStorage.setItem('loanengine_email', response.email);
          localStorage.setItem('loanengine_role', response.role);
        }}
      />
    );
  }

  const logout = () => {
    setToken(null);
    setAuthToken(null);
    setUser({ email: '', role: '' });

    localStorage.removeItem('loanengine_email');
    localStorage.removeItem('loanengine_role');
  };

  return (
    <div className="app-shell">

      <aside className={`sidebar ${mobile ? 'open' : ''}`}>

        <div className="brand">
          <div className="brand-mark">
            <Activity size={21} />
          </div>

          <div>
            <b>LoanEngine</b>
            <span>Credit intelligence</span>
          </div>

          <button
            className="mobile-close"
            onClick={() => setMobile(false)}
          >
            <X size={18} />
          </button>
        </div>

        <div className="workspace-label">
          WORKSPACE
        </div>

        <nav>
          {nav.map(({ label, icon: Icon }) => (
            <button
              key={label}
              className={`nav-item ${active === label ? 'active' : ''}`}
              onClick={() => {
                setActive(label);
                setMobile(false);
              }}
            >
              <Icon size={18} />

              <span>{label}</span>

              {label === 'Eligibility Decisions' && (
                <span className="nav-dot" />
              )}
            </button>
          ))}
        </nav>

        <div className="sidebar-bottom">

          <button className="nav-item">
            <Settings size={18} />
            <span>Settings</span>
          </button>

          <div className="help-card">
            <div className="help-icon">
              <Sparkles size={17} />
            </div>

            <b>Decision intelligence</b>

            <p>
              Transparent, explainable lending decisions.
            </p>

            <button>
              Explore engine
              <ArrowUpRight size={14} />
            </button>
          </div>

          <div className="profile">
            <div className="avatar avatar-admin">
              AD
            </div>

            <div className="profile-info">
              <b>{user.email || 'Signed in'}</b>
              <span>{user.role || 'Authenticated user'}</span>
            </div>

            <MoreHorizontal size={18} className="muted" />
          </div>

        </div>
      </aside>

      <main className="main-area">

        <header className="topbar">

          <button
            className="mobile-menu"
            onClick={() => setMobile(true)}
          >
            <Menu size={20} />
          </button>

          <div className="breadcrumbs">
            <span>Workspace</span>
            <span className="crumb-sep">/</span>
            <b>{active}</b>
          </div>

          <div className="top-actions">

            <div className="environment">
              <span className="live-dot" />
              Demo environment
            </div>

            <button className="icon-button">
              <Bell size={18} />
              <i />
            </button>

            <div className="top-avatar">
              AD
            </div>

            <button
              className="logout-button"
              title="Sign out"
              onClick={logout}
            >
              <LogOut size={16} />
            </button>

          </div>
        </header>

        <div className="content">

          <div className="page-heading">

            <div>
              <div className="eyebrow">
                SATURDAY, NOVEMBER 28, 2026
              </div>

              <h1>
                {active === 'Overview'
                  ? 'Good morning, Admin'
                  : active}
              </h1>

              <p>
                {active === 'Overview'
                  ? 'Here’s what’s happening across your lending portfolio today.'
                  : `Manage and monitor ${active.toLowerCase()} in your lending workspace.`}
              </p>
            </div>

            <button
              className="primary-button"
              onClick={() => setActive('Loan Applications')}
            >
              <Plus size={17} />
              New application
            </button>

          </div>

          {active === 'Overview' ? (

            <>

              <div className="metrics-grid">

                <Metric
                  title="Total applications"
                  value="1,284"
                  change="12.8%"
                  positive
                  subtitle="vs. last month"
                  icon={FileText}
                  accent="blue"
                />

                <Metric
                  title="Approval rate"
                  value="68.4%"
                  change="4.2%"
                  positive
                  subtitle="vs. last month"
                  icon={CircleCheck}
                  accent="green"
                />

                <Metric
                  title="Avg. credit score"
                  value="724"
                  change="18 pts"
                  positive
                  subtitle="vs. last month"
                  icon={Gauge}
                  accent="purple"
                />

                <Metric
                  title="Portfolio value"
                  value="₹4.82 Cr"
                  change="8.6%"
                  positive
                  subtitle="vs. last month"
                  icon={Wallet}
                  accent="amber"
                />

              </div>

              <div className="dashboard-grid">

                <section className="panel trend-panel">

                  <div className="panel-header">

                    <div>
                      <h3>Application activity</h3>
                      <p>
                        Applications received over the last 12 months
                      </p>
                    </div>

                    <button className="select-button">
                      Last 12 months
                      <ChevronDown size={15} />
                    </button>

                  </div>

                  <div className="chart-summary">
                    <strong>1,284</strong>

                    <span className="trend-pill">
                      <ArrowUpRight size={14} />
                      12.8%
                    </span>

                    <span className="chart-summary-label">
                      applications
                    </span>
                  </div>

                  <div className="chart">

                    <div className="chart-grid">
                      <span>1,200</span>
                      <span>900</span>
                      <span>600</span>
                      <span>300</span>
                      <span>0</span>
                    </div>

                    <div className="bars">
                      {chartBars.map((v, i) => (
                        <div className="bar-wrap" key={i}>
                          <div
                            className="bar"
                            style={{ height: `${v}%` }}
                          />

                          <span>
                            {[
                              'Dec', 'Jan', 'Feb', 'Mar',
                              'Apr', 'May', 'Jun', 'Jul',
                              'Aug', 'Sep', 'Oct', 'Nov'
                            ][i]}
                          </span>
                        </div>
                      ))}
                    </div>

                  </div>

                </section>

                <section className="panel decision-panel">

                  <div className="panel-header">

                    <div>
                      <h3>Decision distribution</h3>
                      <p>Current application outcomes</p>
                    </div>

                    <button className="more-button">
                      <MoreHorizontal size={19} />
                    </button>

                  </div>

                  <div className="donut-wrap">
                    <div className="donut">
                      <div className="donut-inner">
                        <strong>1,284</strong>
                        <span>Total</span>
                      </div>
                    </div>
                  </div>

                  <div className="legend">
                    <Legend
                      color="green"
                      label="Approved"
                      value="68.4%"
                    />

                    <Legend
                      color="amber"
                      label="Manual review"
                      value="21.2%"
                    />

                    <Legend
                      color="red"
                      label="Rejected"
                      value="10.4%"
                    />
                  </div>

                </section>

              </div>

              <section className="panel applications-panel">

                <div className="panel-header">

                  <div>
                    <h3>Recent applications</h3>
                    <p>
                      Latest loan applications submitted
                    </p>
                  </div>

                  <button
                    className="text-button"
                    onClick={() => setActive('Loan Applications')}
                  >
                    View all
                    <ArrowUpRight size={15} />
                  </button>

                </div>

                <div className="table-tools">

                  <div className="search-box">
                    <Search size={16} />

                    <input
                      value={query}
                      onChange={e => setQuery(e.target.value)}
                      placeholder="Search applicant or application..."
                    />
                  </div>

                  <button className="filter-button">
                    <SlidersHorizontal size={15} />
                    Filters
                  </button>

                </div>

                <ApplicationTable rows={filtered} />

              </section>

            </>

          ) : active === 'Customers' ? (
            <section className="panel applications-panel">
              <div className="panel-header">
                <div>
                  <h3>Customers</h3>
                  <p>Live customer data from your backend</p>
                </div>
                <span className="status approved">{customers.length} customers</span>
              </div>

              {customersLoading ? (
                <p style={{ padding: '24px' }}>Loading customers...</p>
              ) : customersError ? (
                <p style={{ padding: '24px', color: '#dc2626' }}>{customersError}</p>
              ) : customers.length === 0 ? (
                <p style={{ padding: '24px' }}>No customers found.</p>
              ) : (
                <div className="table-scroll">
                  <table>
                    <thead>
                      <tr>
                        <th>Customer</th>
                        <th>Email</th>
                        <th>Phone</th>
                        <th>Date of birth</th>
                        <th>Created</th>
                      </tr>
                    </thead>
                    <tbody>
                      {customers.map(customer => (
                        <tr key={customer.id}>
                          <td>
                            <div className="customer-cell">
                              <div className="avatar">{`${customer.firstName?.[0] || ''}${customer.lastName?.[0] || ''}`}</div>
                              <div><b>{customer.firstName} {customer.lastName}</b><small>ID: {customer.id}</small></div>
                            </div>
                          </td>
                          <td>{customer.email}</td>
                          <td>{customer.phoneNumber || '—'}</td>
                          <td>{customer.dateOfBirth || '—'}</td>
                          <td>{customer.createdAt ? new Date(customer.createdAt).toLocaleDateString() : '—'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          ) : (
            <section className="panel placeholder-panel">
              <div className="placeholder-icon"><Sparkles size={23} /></div>
              <h2>{active}</h2>
              <p>This workspace is designed. Next, we'll connect it to your existing Spring Boot APIs and make each action functional.</p>
              <div className="placeholder-actions">
                <button className="primary-button" onClick={() => setActive('Overview')}>Back to overview</button>
                <button className="secondary-button">API integration next</button>
              </div>
            </section>
          )}

          <footer className="footer">
            <span>
              LoanEngine <b>•</b> Credit decision platform
            </span>

            <span>
              Illustrative demo data · Not real bureau information
            </span>
          </footer>

        </div>
      </main>
    </div>
  );
}

function AuthScreen({ onAuthenticated }) {

  const [mode, setMode] = useState('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  async function submit(e) {
    e.preventDefault();

    setBusy(true);
    setError('');
    setNotice('');

    try {

      if (mode === 'register') {

        await authApi.register(email, password);

        setNotice(
          'Registration successful. You can now sign in.'
        );

        setMode('login');

      } else {

        const result = await authApi.login(email, password);

        onAuthenticated(result);

      }

    } catch (err) {

      setError(err.message || 'Unable to authenticate.');

    } finally {

      setBusy(false);

    }
  }

  return (

    <div className="auth-page">

      <div className="auth-card">

        <div className="auth-brand">

          <div className="brand-mark">
            <Activity size={22} />
          </div>

          <div>
            <b>LoanEngine</b>
            <span>Credit intelligence platform</span>
          </div>

        </div>

        <div className="auth-title">

          <h1>
            {mode === 'login'
              ? 'Welcome back'
              : 'Create your account'}
          </h1>

          <p>
            {mode === 'login'
              ? 'Sign in to your lending workspace.'
              : 'Register a demo account to get started.'}
          </p>

        </div>

        <form
          onSubmit={submit}
          className="auth-form"
        >

          <label>Email address</label>

          <input
            type="email"
            autoComplete="email"
            value={email}
            onChange={e => setEmail(e.target.value)}
            placeholder="you@example.com"
            required
          />

          <label>Password</label>

          <input
            type="password"
            autoComplete={
              mode === 'login'
                ? 'current-password'
                : 'new-password'
            }
            value={password}
            onChange={e => setPassword(e.target.value)}
            placeholder="At least 8 characters"
            minLength={8}
            required
          />

          {error && (
            <div className="auth-error">
              {error}
            </div>
          )}

          {notice && (
            <div className="auth-success">
              {notice}
            </div>
          )}

          <button
            className="auth-submit"
            disabled={busy}
          >
            {busy
              ? 'Please wait…'
              : mode === 'login'
                ? 'Sign in'
                : 'Create account'}

            <LockKeyhole size={15} />
          </button>

        </form>

        <div className="auth-switch">

          {mode === 'login' ? (

            <>
              Don't have an account?

              <button
                onClick={() => {
                  setMode('register');
                  setError('');
                  setNotice('');
                }}
              >
                Register
              </button>
            </>

          ) : (

            <>
              Already registered?

              <button
                onClick={() => {
                  setMode('login');
                  setError('');
                  setNotice('');
                }}
              >
                Sign in
              </button>
            </>

          )}

        </div>

        <div className="auth-footnote">
          Secure authentication · JWT access token
        </div>

      </div>

    </div>
  );
}

function Metric({
  title,
  value,
  change,
  positive,
  subtitle,
  icon: Icon,
  accent
}) {

  return (

    <div className="metric-card">

      <div className="metric-top">

        <span>{title}</span>

        <div className={`metric-icon ${accent}`}>
          <Icon size={18} />
        </div>

      </div>

      <div className="metric-value">
        {value}
      </div>

      <div className="metric-foot">

        <span className={`change ${positive ? 'positive' : 'negative'}`}>

          {positive
            ? <ArrowUpRight size={13} />
            : <ArrowDownRight size={13} />}

          {change}

        </span>

        <span>{subtitle}</span>

      </div>

    </div>
  );
}

function Legend({ color, label, value }) {

  return (

    <div className="legend-item">

      <span className={`legend-dot ${color}`} />

      <span>{label}</span>

      <b>{value}</b>

    </div>
  );
}

function ApplicationTable({ rows }) {

  return (

    <div className="table-scroll">

      <table>

        <thead>

          <tr>
            <th>Applicant</th>
            <th>Application ID</th>
            <th>Loan amount</th>
            <th>Credit score</th>
            <th>Status</th>
            <th>Date</th>
            <th></th>
          </tr>

        </thead>

        <tbody>

          {rows.map(r => (

            <tr key={r.id}>

              <td>

                <div className="customer-cell">

                  <div className="avatar">
                    {r.initials}
                  </div>

                  <div>
                    <b>{r.customer}</b>
                    <small>{r.purpose}</small>
                  </div>

                </div>

              </td>

              <td className="id-cell">
                {r.id}
              </td>

              <td className="amount-cell">
                {r.amount}
              </td>

              <td>
                <Score score={r.score} />
              </td>

              <td>
                <Status status={r.status} />
              </td>

              <td className="date-cell">
                {r.date}
              </td>

              <td>
                <button className="row-more">
                  <MoreHorizontal size={17} />
                </button>
              </td>

            </tr>

          ))}

        </tbody>

      </table>

    </div>
  );
}

function Score({ score }) {

  return (

    <div className="score-cell">

      <span
        className={`score-number ${
          score >= 750
            ? 'high'
            : score >= 650
              ? 'medium'
              : 'low'
        }`}
      >
        {score}
      </span>

      <div className="score-track">

        <span
          style={{
            width: `${(score - 300) / 6}%`
          }}
        />

      </div>

    </div>
  );
}

function Status({ status }) {

  const cls = status.toLowerCase().replace(' ', '-');

  return (

    <span className={`status ${cls}`}>

      <i />

      {status}

    </span>
  );
}

createRoot(document.getElementById('root')).render(<App />);