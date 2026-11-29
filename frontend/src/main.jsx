import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { LayoutDashboard, Users, FileText, Gauge, ShieldCheck, History, Settings, Search, Bell, ChevronDown, ArrowUpRight, ArrowDownRight, CircleCheck, Clock3, XCircle, Plus, MoreHorizontal, Menu, Sparkles, Wallet, Activity, SlidersHorizontal, LogOut, LockKeyhole, X } from 'lucide-react';

import { authApi, customerApi, loanApi, creditApi, getToken, setToken } from './api';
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

    const isCustomer = (user.role || '').toUpperCase().includes('CUSTOMER');

    const [active, setActive] = useState(() => {
        const storedRole = (localStorage.getItem('loanengine_role') || '').toUpperCase();

        return storedRole.includes('CUSTOMER')
            ? 'Customer Portal'
            : 'Overview';
    });
    const [mobile, setMobile] = useState(false);
    const [query, setQuery] = useState('');
    const [customers, setCustomers] = useState([]);
    const [customersLoading, setCustomersLoading] = useState(false);
    const [customersError, setCustomersError] = useState('');
    const [loanApplications, setLoanApplications] = useState([]);
    const [loansLoading, setLoansLoading] = useState(false);
    const [loansError, setLoansError] = useState('');
    const [scoringCustomerId, setScoringCustomerId] = useState('');
    const [scoreResult, setScoreResult] = useState(null);
    const [scoringLoading, setScoringLoading] = useState(false);
    const [scoringError, setScoringError] = useState('');
    const [latestCreditProfile, setLatestCreditProfile] = useState(null);
    const [profileMissing, setProfileMissing] = useState(false);
    const [profileChecking, setProfileChecking] = useState(false);
    const [profileSubmitting, setProfileSubmitting] = useState(false);
    const [profileError, setProfileError] = useState('');
    const [profileSuccess, setProfileSuccess] = useState('');
    const [creditProfileForm, setCreditProfileForm] = useState({
        monthlyIncome: '', monthlyDebtObligations: '', employmentType: 'SALARIED',
        revolvingCreditLimit: '', revolvingCreditBalance: '',
        totalPaymentsLast12Months: '', onTimePaymentsLast12Months: '',
        securedCreditAccounts: '', unsecuredCreditAccounts: '',
        creditHistoryMonths: '', asOfDate: new Date().toISOString().slice(0, 10),
    });
    const [showApplicationForm, setShowApplicationForm] = useState(false);
    const [applicationForm, setApplicationForm] = useState({ customerId: '', loanAmount: '', interestRate: '10.5', tenureMonths: '36', purpose: '' });
    const [applicationSubmitting, setApplicationSubmitting] = useState(false);
    const [applicationFormError, setApplicationFormError] = useState('');
    const [applicationFormSuccess, setApplicationFormSuccess] = useState('');
    const [eligibilityLoanId, setEligibilityLoanId] = useState('');
    const [eligibilityResult, setEligibilityResult] = useState(null);
    const [eligibilityLoading, setEligibilityLoading] = useState(false);
    const [eligibilityHistoryLoading, setEligibilityHistoryLoading] = useState(false);
    const [eligibilityError, setEligibilityError] = useState('');
    const [historyLoanId, setHistoryLoanId] = useState('');
    const [decisionHistory, setDecisionHistory] = useState([]);
    const [historyLoading, setHistoryLoading] = useState(false);
    const [historyError, setHistoryError] = useState('');
    const [dashboardLoading, setDashboardLoading] = useState(false);
    const [dashboardError, setDashboardError] = useState('');
    const [dashboardDecisions, setDashboardDecisions] = useState([]);
    const [myApplications, setMyApplications] = useState([]);
    const [myApplicationsLoading, setMyApplicationsLoading] = useState(false);
    const [myApplicationsError, setMyApplicationsError] = useState('');
    const [customerFormOpen, setCustomerFormOpen] = useState(false);
    const [customerForm, setCustomerForm] = useState({ loanAmount: '', interestRate: '10.5', tenureMonths: '36', loanPurpose: '' });
    const [customerSubmitting, setCustomerSubmitting] = useState(false);
    const [customerFormError, setCustomerFormError] = useState('');
    const [customerFormSuccess, setCustomerFormSuccess] = useState('');


    useEffect(() => {
        if (!isCustomer || active !== 'Customer Portal' || !token) return;
        setMyApplicationsLoading(true);
        setMyApplicationsError('');
        loanApi.getMyApplications()
            .then(data => setMyApplications(Array.isArray(data) ? data : []))
            .catch(error => setMyApplicationsError(error.message || 'Unable to load your applications.'))
            .finally(() => setMyApplicationsLoading(false));
    }, [active, token, isCustomer]);

    async function submitCustomerApplication(e) {
        e.preventDefault();
        setCustomerFormError('');
        setCustomerFormSuccess('');
        setCustomerSubmitting(true);
        try {
            const payload = {
                loanAmount: Number(customerForm.loanAmount),
                interestRate: Number(customerForm.interestRate),
                tenureMonths: Number(customerForm.tenureMonths),
                loanPurpose: customerForm.loanPurpose.trim(),
            };
            await loanApi.createMyApplication(payload);
            setCustomerFormSuccess('Your loan application was submitted successfully.');
            setCustomerForm({ loanAmount: '', interestRate: '10.5', tenureMonths: '36', loanPurpose: '' });
            setCustomerFormOpen(false);
            const data = await loanApi.getMyApplications();
            setMyApplications(Array.isArray(data) ? data : []);
        } catch (error) {
            setCustomerFormError(error.message || 'Unable to submit your application.');
        } finally {
            setCustomerSubmitting(false);
        }
    }

    useEffect(() => {
        if (isCustomer || active !== 'Customers' || !token) return;

        setCustomersLoading(true);
        setCustomersError('');
        customerApi.getAll()
            .then(data => setCustomers(Array.isArray(data) ? data : []))
            .catch(error => setCustomersError(error.message || 'Unable to load customers.'))
            .finally(() => setCustomersLoading(false));
    }, [active, token, isCustomer]);

    useEffect(() => {
        if (isCustomer || active !== 'Credit Scoring' || !token) return;
        setCustomersLoading(true);
        setCustomersError('');
        customerApi.getAll()
            .then(data => {
                const list = Array.isArray(data) ? data : [];
                setCustomers(list);
                if (list.length && !scoringCustomerId) setScoringCustomerId(String(list[0].id));
            })
            .catch(error => setCustomersError(error.message || 'Unable to load customers.'))
            .finally(() => setCustomersLoading(false));
    }, [active, token]);

    useEffect(() => {
        if (isCustomer || active !== 'Credit Scoring' || !token || !scoringCustomerId) return;
        let cancelled = false;
        setProfileChecking(true);
        setLatestCreditProfile(null);
        setProfileMissing(false);
        setProfileError('');
        setProfileSuccess('');
        creditApi.getLatestProfile(scoringCustomerId)
            .then(profile => { if (!cancelled) { setLatestCreditProfile(profile); setProfileMissing(false); } })
            .catch(error => {
                if (!cancelled && /no credit profile|credit profile not found/i.test(error.message || '')) {
                    setLatestCreditProfile(null);
                    setProfileMissing(true);
                } else if (!cancelled) {
                    setProfileError(error.message || 'Unable to check credit profile.');
                }
            })
            .finally(() => { if (!cancelled) setProfileChecking(false); });
        return () => { cancelled = true; };
    }, [active, token, isCustomer, scoringCustomerId]);

    async function createCreditProfile(e) {
        e.preventDefault();
        if (!scoringCustomerId) return;
        setProfileError('');
        setProfileSuccess('');
        setProfileSubmitting(true);
        try {
            if (Number(creditProfileForm.onTimePaymentsLast12Months) > Number(creditProfileForm.totalPaymentsLast12Months)) {
                setProfileError('On-time payments cannot exceed total payments.');
                setProfileSubmitting(false);
                return;
            }
            const payload = {
                customerId: Number(scoringCustomerId),
                monthlyIncome: Number(creditProfileForm.monthlyIncome),
                monthlyDebtObligations: Number(creditProfileForm.monthlyDebtObligations),
                employmentType: creditProfileForm.employmentType,
                revolvingCreditLimit: Number(creditProfileForm.revolvingCreditLimit),
                revolvingCreditBalance: Number(creditProfileForm.revolvingCreditBalance),
                totalPaymentsLast12Months: Number(creditProfileForm.totalPaymentsLast12Months),
                onTimePaymentsLast12Months: Number(creditProfileForm.onTimePaymentsLast12Months),
                securedCreditAccounts: Number(creditProfileForm.securedCreditAccounts),
                unsecuredCreditAccounts: Number(creditProfileForm.unsecuredCreditAccounts),
                creditHistoryMonths: Number(creditProfileForm.creditHistoryMonths),
                asOfDate: creditProfileForm.asOfDate,
            };
            const created = await creditApi.createProfile(payload);
            setLatestCreditProfile(created);
            setProfileMissing(false);
            setProfileSuccess('Credit profile saved successfully. You can now generate the credit score.');
        } catch (error) {
            setProfileError(error.message || 'Unable to save credit profile.');
        } finally {
            setProfileSubmitting(false);
        }
    }

    async function generateCreditScore() {
        if (!scoringCustomerId) return;
        setScoringLoading(true);
        setScoringError('');
        setScoreResult(null);
        try {
            const result = await creditApi.score(scoringCustomerId);
            setScoreResult(result);
        } catch (error) {
            setScoringError(error.message || 'Unable to generate credit score.');
        } finally {
            setScoringLoading(false);
        }
    }

    useEffect(() => {
        if (isCustomer || !['Loan Applications', 'Eligibility Decisions', 'Decision History'].includes(active) || !token) return;

        setLoansLoading(true);
        setLoansError('');
        Promise.all([loanApi.getAll(), customerApi.getAll()])
            .then(([loanData, customerData]) => {
                const loadedApplications = Array.isArray(loanData) ? loanData : [];
                setLoanApplications(loadedApplications);
                setCustomers(Array.isArray(customerData) ? customerData : []);
                if (loadedApplications.length && !historyLoanId) setHistoryLoanId(String(loadedApplications[0].id));
                if (active === 'Eligibility Decisions' && loadedApplications.length && !eligibilityLoanId) {
                    setEligibilityLoanId(String(loadedApplications[0].id));
                }
            })
            .catch(error => setLoansError(error.message || 'Unable to load loan applications.'))
            .finally(() => setLoansLoading(false));
    }, [active, token, isCustomer]);

    useEffect(() => {
        if (isCustomer || active !== 'Overview' || !token) return;
        let cancelled = false;
        setDashboardLoading(true);
        setDashboardError('');
        Promise.all([loanApi.getAll(), customerApi.getAll()])
            .then(async ([loanData, customerData]) => {
                const loadedLoans = Array.isArray(loanData) ? loanData : [];
                const loadedCustomers = Array.isArray(customerData) ? customerData : [];
                const historyResponses = await Promise.allSettled(
                    loadedLoans.map(application => loanApi.history(application.id))
                );
                const decisions = historyResponses.flatMap((result, index) =>
                    result.status === 'fulfilled' && Array.isArray(result.value?.history)
                        ? result.value.history.map(decision => ({ ...decision, applicationId: loadedLoans[index].id }))
                        : []
                );
                if (!cancelled) {
                    setLoanApplications(loadedLoans);
                    setCustomers(loadedCustomers);
                    setDashboardDecisions(decisions);
                }
            })
            .catch(error => {
                if (!cancelled) setDashboardError(error.message || 'Unable to load dashboard data.');
            })
            .finally(() => {
                if (!cancelled) setDashboardLoading(false);
            });
        return () => { cancelled = true; };
    }, [active, token, isCustomer]);

    // Restore the most recent eligibility result from persisted decision history
    // whenever the Eligibility Decisions page/application is selected or refreshed.
    useEffect(() => {
        if (active !== 'Eligibility Decisions' || !token || !eligibilityLoanId) return;
        let cancelled = false;
        setEligibilityResult(null);
        setEligibilityError('');
        setEligibilityHistoryLoading(true);
        loanApi.history(eligibilityLoanId)
            .then(response => {
                const latest = Array.isArray(response?.history) ? response.history[0] : null;
                if (!cancelled && latest) {
                    setEligibilityResult({
                        decision: latest.decision,
                        reasons: latest.reasons || [],
                        debtToIncomeRatio: latest.debtToIncomeRatio,
                        creditScore: latest.creditScore,
                        creditRiskCategory: latest.creditRiskCategory,
                        ruleVersion: latest.ruleVersion,
                        evaluatedAt: latest.evaluatedAt,
                        historyId: latest.id,
                    });
                }
            })
            .catch(error => {
                if (!cancelled) setEligibilityError(error.message || 'Unable to load previous eligibility decision.');
            })
            .finally(() => { if (!cancelled) setEligibilityHistoryLoading(false); });
        return () => { cancelled = true; };
    }, [active, token, eligibilityLoanId]);

    useEffect(() => {
        if (active !== 'Decision History' || !token || !historyLoanId) return;
        setHistoryLoading(true);
        setHistoryError('');
        setDecisionHistory([]);
        loanApi.history(historyLoanId)
            .then(response => setDecisionHistory(Array.isArray(response?.history) ? response.history : []))
            .catch(error => setHistoryError(error.message || 'Unable to load decision history.'))
            .finally(() => setHistoryLoading(false));
    }, [active, token, historyLoanId]);

    async function evaluateEligibility() {
        if (!eligibilityLoanId || eligibilityResult || eligibilityHistoryLoading) return;
        setEligibilityLoading(true);
        setEligibilityError('');
        setEligibilityResult(null);
        try {
            const selectedApplication = loanApplications.find(app => String(app.id) === String(eligibilityLoanId));
            if (selectedApplication?.customerId) {
                try {
                    await creditApi.getLatestProfile(selectedApplication.customerId);
                } catch (profileError) {
                    if (/no credit profile|credit profile not found/i.test(profileError.message || '')) {
                        setEligibilityError(`Customer #${selectedApplication.customerId} has no credit profile. Create one in Credit Scoring before evaluating eligibility.`);
                        return;
                    }
                    throw profileError;
                }
            }
            const result = await loanApi.evaluate(eligibilityLoanId);
            setEligibilityResult(result);
        } catch (error) {
            setEligibilityError(error.message || 'Unable to evaluate loan eligibility.');
        } finally {
            setEligibilityLoading(false);
        }
    }

    async function submitLoanApplication(e) {
        e.preventDefault();
        setApplicationFormError('');
        setApplicationFormSuccess('');
        setApplicationSubmitting(true);
        try {
            const payload = {
                customerId: Number(applicationForm.customerId),
                loanAmount: Number(applicationForm.loanAmount),
                interestRate: Number(applicationForm.interestRate),
                tenureMonths: Number(applicationForm.tenureMonths),
                loanPurpose: applicationForm.purpose.trim(),
            };
            await loanApi.create(payload);
            setApplicationFormSuccess('Loan application created successfully.');
            setApplicationForm({ customerId: '', loanAmount: '', interestRate: '10.5', tenureMonths: '36', purpose: '' });
            // Refresh the live application list and customer names.
            const [loanData, customerData] = await Promise.all([loanApi.getAll(), customerApi.getAll()]);
            setLoanApplications(Array.isArray(loanData) ? loanData : []);
            setCustomers(Array.isArray(customerData) ? customerData : []);
        } catch (error) {
            setApplicationFormError(error.message || 'Unable to create loan application.');
        } finally {
            setApplicationSubmitting(false);
        }
    }

    const dashboardRows = loanApplications.map(application => {
        const customer = customers.find(c => c.id === application.customerId);
        const customerName = customer ? ([customer.firstName, customer.lastName].filter(Boolean).join(' ') || `Customer #${application.customerId}`) : `Customer #${application.customerId}`;
        const latestDecision = dashboardDecisions
            .filter(decision => decision.applicationId === application.id || decision.loanApplicationId === application.id)
            .sort((a, b) => new Date(b.evaluatedAt || b.createdAt || 0) - new Date(a.evaluatedAt || a.createdAt || 0))[0];
        return {
            id: `LN-${String(application.id).padStart(4, '0')}`,
            customer: customerName,
            initials: customerName.split(' ').map(part => part[0]).join('').slice(0, 2),
            amount: Number(application.loanAmount || 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }),
            purpose: application.loanPurpose || '—',
            score: latestDecision?.creditScore ?? null,
            status: latestDecision?.decision ? latestDecision.decision.replaceAll('_', ' ') : (application.status || 'Pending').replaceAll('_', ' '),
            date: application.createdAt ? new Date(application.createdAt).toLocaleDateString('en-IN') : '—',
            createdAt: application.createdAt,
        };
    }).sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0));

    const filtered = dashboardRows.filter(a =>
        `${a.customer} ${a.id} ${a.purpose}`.toLowerCase().includes(query.toLowerCase())
    );

    const decisionCounts = dashboardDecisions.reduce((counts, decision) => {
        const key = String(decision.decision || '').toUpperCase();
        if (key === 'APPROVED') counts.approved += 1;
        else if (key === 'REJECTED') counts.rejected += 1;
        else if (key === 'MANUAL_REVIEW') counts.manualReview += 1;
        return counts;
    }, { approved: 0, rejected: 0, manualReview: 0 });
    const totalDecisions = decisionCounts.approved + decisionCounts.rejected + decisionCounts.manualReview;
    const approvalRate = totalDecisions ? (decisionCounts.approved / totalDecisions * 100).toFixed(1) : '0.0';
    const averageScore = dashboardDecisions.filter(d => d.creditScore != null).length
        ? Math.round(dashboardDecisions.reduce((sum, d) => sum + (d.creditScore || 0), 0) / dashboardDecisions.filter(d => d.creditScore != null).length)
        : null;
    const portfolioValue = loanApplications.reduce((sum, application) => sum + Number(application.loanAmount || 0), 0);

    const monthlyApplicationCounts = Array.from({ length: 12 }, (_, index) => {
        const monthDate = new Date();
        monthDate.setDate(1);
        monthDate.setMonth(monthDate.getMonth() - (11 - index));
        return { month: monthDate.toLocaleString('en-IN', { month: 'short' }), count: loanApplications.filter(application => {
                if (!application.createdAt) return false;
                const created = new Date(application.createdAt);
                return created.getMonth() === monthDate.getMonth() && created.getFullYear() === monthDate.getFullYear();
            }).length };
    });
    const maxMonthlyCount = Math.max(1, ...monthlyApplicationCounts.map(item => item.count));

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

                    const authenticatedRole = (response.role || '').toUpperCase();
                    setActive(authenticatedRole.includes('CUSTOMER') ? 'Customer Portal' : 'Overview');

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
                    {isCustomer ? (
                        <button
                            className={`nav-item ${active === 'Customer Portal' ? 'active' : ''}`}
                            onClick={() => {
                                setActive('Customer Portal');
                                setMobile(false);
                            }}
                        >
                            <LayoutDashboard size={18} />
                            <span>Customer Portal</span>
                        </button>
                    ) : (
                        nav.map(({ label, icon: Icon }) => (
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
                        ))
                    )}
                </nav>

                <div className="sidebar-bottom">

                    {!isCustomer && (
                        <>
                            <button
                                className={`nav-item ${active === 'Settings' ? 'active' : ''}`}
                                onClick={() => {
                                    setActive('Settings');
                                    setMobile(false);
                                }}
                            >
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
                        </>
                    )}

                    <div className="profile">
                        <div className="avatar avatar-admin">
                            {user.email
                                ? user.email.substring(0, 2).toUpperCase()
                                : 'U'}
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
                                    ? `Good morning, ${user?.email?.split('@')[0] || 'User'}`
                                    : active}
                            </h1>

                            <p>
                                {active === 'Overview'
                                    ? 'Here’s what’s happening across your lending portfolio today.'
                                    : `Manage and monitor ${active.toLowerCase()} in your lending workspace.`}
                            </p>
                        </div>

                        {!isCustomer && (
                            <button
                                className="primary-button"
                                onClick={() => {
                                    setActive('Loan Applications');
                                    setShowApplicationForm(true);
                                    setApplicationFormError('');
                                    setApplicationFormSuccess('');
                                }}
                            >
                                <Plus size={17} />
                                New application
                            </button>
                        )}

                    </div>

                    {active === 'Customer Portal' ? (
                        <section className="customer-portal">
                            <div className="portal-welcome panel">
                                <div>
                                    <span className="portal-kicker">CUSTOMER SELF-SERVICE</span>
                                    <h2>Welcome to your loan dashboard</h2>
                                    <p>Apply for a loan and track the status of applications submitted using your account.</p>
                                </div>
                                <button className="primary-button" onClick={() => {
                                    setCustomerFormOpen(value => !value);
                                    setCustomerFormError('');
                                    setCustomerFormSuccess('');
                                }}>
                                    <Plus size={17} /> {customerFormOpen ? 'Close form' : 'Apply for a loan'}
                                </button>
                            </div>

                            {customerFormSuccess && <div className="portal-message success">{customerFormSuccess}</div>}
                            {customerFormError && <div className="portal-message error">{customerFormError}</div>}

                            {customerFormOpen && (
                                <form className="panel customer-application-form" onSubmit={submitCustomerApplication}>
                                    <div className="panel-header">
                                        <div><h3>New loan application</h3><p>Tell us about the loan you need.</p></div>
                                    </div>
                                    <div className="portal-form-grid">
                                        <label>Loan amount (₹)
                                            <input type="number" min="1" step="0.01" value={customerForm.loanAmount} onChange={e => setCustomerForm({...customerForm, loanAmount:e.target.value})} required />
                                        </label>
                                        <label>Annual interest rate (%)
                                            <input type="number" min="0" step="0.01" value={customerForm.interestRate} onChange={e => setCustomerForm({...customerForm, interestRate:e.target.value})} required />
                                        </label>
                                        <label>Tenure (months)
                                            <input type="number" min="1" step="1" value={customerForm.tenureMonths} onChange={e => setCustomerForm({...customerForm, tenureMonths:e.target.value})} required />
                                        </label>
                                        <label>Loan purpose
                                            <input type="text" maxLength="255" value={customerForm.loanPurpose} onChange={e => setCustomerForm({...customerForm, loanPurpose:e.target.value})} placeholder="e.g. Home renovation" required />
                                        </label>
                                    </div>
                                    <div className="portal-form-actions">
                                        <button type="button" className="secondary-button" onClick={() => setCustomerFormOpen(false)}>Cancel</button>
                                        <button type="submit" className="primary-button" disabled={customerSubmitting}>{customerSubmitting ? 'Submitting…' : 'Submit application'}</button>
                                    </div>
                                </form>
                            )}

                            <div className="panel portal-applications">
                                <div className="panel-header">
                                    <div><h3>My loan applications</h3><p>Applications associated with your authenticated account</p></div>
                                    <span className="status approved">{myApplications.length} total</span>
                                </div>
                                {myApplicationsLoading ? <div className="portal-empty">Loading your applications…</div>
                                    : myApplicationsError ? <div className="portal-message error">{myApplicationsError}</div>
                                        : myApplications.length === 0 ? <div className="portal-empty"><FileText size={30}/><b>No applications yet</b><span>Start by submitting your first loan application.</span></div>
                                            : <div className="portal-application-list">
                                                {myApplications.slice().sort((a,b) => new Date(b.createdAt || 0)-new Date(a.createdAt || 0)).map(application => (
                                                    <article className="portal-application-card" key={application.id}>
                                                        <div className="portal-application-main">
                                                            <div className="portal-application-icon"><FileText size={19}/></div>
                                                            <div><b>Application #{application.id}</b><span>{application.loanPurpose || 'Loan application'} · {application.createdAt ? new Date(application.createdAt).toLocaleDateString('en-IN') : 'Date unavailable'}</span></div>
                                                        </div>
                                                        <div className="portal-application-amount">₹{Number(application.loanAmount || 0).toLocaleString('en-IN')}</div>
                                                        <Status status={(application.status || 'PENDING').replaceAll('_',' ')} />
                                                        <div className="portal-application-meta">{application.tenureMonths} months · {application.interestRate}% interest</div>
                                                    </article>
                                                ))}
                                            </div>}
                            </div>
                            <p className="portal-disclaimer">Demo environment · Loan application status is subject to review. Illustrative data only.</p>
                        </section>
                    ) : active === 'Overview' ? (

                        <>

                            {dashboardLoading && <p>Loading live dashboard data...</p>}
                            {dashboardError && <p style={{ color: '#dc2626' }}>{dashboardError}</p>}

                            <div className="metrics-grid">

                                <Metric
                                    title="Total applications"
                                    value={loanApplications.length.toLocaleString('en-IN')}
                                    change="Live data"
                                    positive
                                    subtitle="from backend"
                                    icon={FileText}
                                    accent="blue"
                                />

                                <Metric
                                    title="Approval rate"
                                    value={`${approvalRate}%`}
                                    change="Live data"
                                    positive
                                    subtitle={`${totalDecisions} recorded decisions`}
                                    icon={CircleCheck}
                                    accent="green"
                                />

                                <Metric
                                    title="Avg. credit score"
                                    value={averageScore ?? 'N/A'}
                                    change="Live data"
                                    positive
                                    subtitle="from evaluated applications"
                                    icon={Gauge}
                                    accent="purple"
                                />

                                <Metric
                                    title="Portfolio value"
                                    value={portfolioValue.toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })}
                                    change="Live data"
                                    positive
                                    subtitle="total applied amount"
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
                                        <strong>{loanApplications.length.toLocaleString('en-IN')}</strong>

                                        <span className="trend-pill">
                      <ArrowUpRight size={14} />
                      Live
                    </span>

                                        <span className="chart-summary-label">
                      applications
                    </span>
                                    </div>

                                    <div className="chart">

                                        <div className="chart-grid">
                                            <span>{maxMonthlyCount}</span>
                                            <span>{Math.ceil(maxMonthlyCount * 0.75)}</span>
                                            <span>{Math.ceil(maxMonthlyCount * 0.5)}</span>
                                            <span>{Math.ceil(maxMonthlyCount * 0.25)}</span>
                                            <span>0</span>
                                        </div>

                                        <div className="bars">
                                            {monthlyApplicationCounts.map((item, i) => (
                                                <div className="bar-wrap" key={`${item.month}-${i}`} title={`${item.month}: ${item.count} applications`}>
                                                    <div className="bar" style={{ height: `${item.count ? Math.max(5, item.count / maxMonthlyCount * 100) : 0}%` }} />
                                                    <span>{item.month}</span>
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
                                                <strong>{totalDecisions}</strong>
                                                <span>Total</span>
                                            </div>
                                        </div>
                                    </div>

                                    <div className="legend">
                                        <Legend
                                            color="green"
                                            label="Approved"
                                            value={`${totalDecisions ? (decisionCounts.approved / totalDecisions * 100).toFixed(1) : '0.0'}% (${decisionCounts.approved})`}
                                        />

                                        <Legend
                                            color="amber"
                                            label="Manual review"
                                            value={`${totalDecisions ? (decisionCounts.manualReview / totalDecisions * 100).toFixed(1) : '0.0'}% (${decisionCounts.manualReview})`}
                                        />

                                        <Legend
                                            color="red"
                                            label="Rejected"
                                            value={`${totalDecisions ? (decisionCounts.rejected / totalDecisions * 100).toFixed(1) : '0.0'}% (${decisionCounts.rejected})`}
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

                    ) : active === 'Loan Applications' ? (
                        <section className="panel applications-panel">
                            <div className="panel-header">
                                <div>
                                    <h3>Loan Applications</h3>
                                    <p>Live loan application data from your backend</p>
                                </div>
                                <span className="status approved">{loanApplications.length} applications</span>
                            </div>

                            {showApplicationForm && (
                                <form onSubmit={submitLoanApplication} style={{ margin: '20px', padding: '22px', border: '1px solid #e2e8f0', borderRadius: '12px', display: 'grid', gap: '14px' }}>
                                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                                        <h3 style={{ margin: 0 }}>Create loan application</h3>
                                        <button type="button" className="secondary-button" onClick={() => setShowApplicationForm(false)}>Cancel</button>
                                    </div>
                                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '14px' }}>
                                        <label style={{ display: 'grid', gap: '7px' }}>Customer
                                            <select required value={applicationForm.customerId} onChange={e => setApplicationForm(prev => ({ ...prev, customerId: e.target.value }))} style={{ padding: '11px', borderRadius: '8px', border: '1px solid #dbe2ee' }}>
                                                <option value="">Select customer</option>
                                                {customers.map(c => <option key={c.id} value={c.id}>{[c.firstName, c.lastName].filter(Boolean).join(' ') || 'Customer'} (ID: {c.id})</option>)}
                                            </select>
                                        </label>
                                        <label style={{ display: 'grid', gap: '7px' }}>Loan amount (₹)
                                            <input
                                                required
                                                type="text"
                                                inputMode="numeric"
                                                pattern="[0-9]+"
                                                value={applicationForm.loanAmount}
                                                onChange={e => setApplicationForm(prev => ({
                                                    ...prev,
                                                    loanAmount: e.target.value.replace(/\D/g, '')
                                                }))}
                                                placeholder="500000"
                                                style={{ padding: '11px', borderRadius: '8px', border: '1px solid #dbe2ee', width: '100%', boxSizing: 'border-box' }}
                                            />      </label>
                                        <label style={{ display: 'grid', gap: '7px' }}>Interest rate (%)
                                            <input required type="number" min="0.01" max="100" step="0.01" value={applicationForm.interestRate} onChange={e => setApplicationForm(prev => ({ ...prev, interestRate: e.target.value }))} style={{ padding: '11px', borderRadius: '8px', border: '1px solid #dbe2ee' }} />
                                        </label>
                                        <label style={{ display: 'grid', gap: '7px' }}>Tenure (months)
                                            <input required type="number" min="1" max="600" step="1" value={applicationForm.tenureMonths} onChange={e => setApplicationForm(prev => ({ ...prev, tenureMonths: e.target.value }))} style={{ padding: '11px', borderRadius: '8px', border: '1px solid #dbe2ee' }} />
                                        </label>
                                        <label style={{ display: 'grid', gap: '7px' }}>Loan purpose
                                            <input required maxLength="100" value={applicationForm.purpose} onChange={e => setApplicationForm(prev => ({ ...prev, purpose: e.target.value }))} placeholder="Home renovation, personal loan..." style={{ padding: '11px', borderRadius: '8px', border: '1px solid #dbe2ee' }} />
                                        </label>
                                    </div>
                                    {applicationFormError && <p style={{ color: '#dc2626', margin: 0 }}>{applicationFormError}</p>}
                                    {applicationFormSuccess && <p style={{ color: '#15803d', margin: 0 }}>{applicationFormSuccess}</p>}
                                    <button className="primary-button" type="submit" disabled={applicationSubmitting || customers.length === 0}>
                                        {applicationSubmitting ? 'Submitting application...' : 'Submit application'}
                                    </button>
                                </form>
                            )}

                            {loansLoading ? (
                                <p style={{ padding: '24px' }}>Loading loan applications...</p>
                            ) : loansError ? (
                                <p style={{ padding: '24px', color: '#dc2626' }}>{loansError}</p>
                            ) : loanApplications.length === 0 ? (
                                <p style={{ padding: '24px' }}>No loan applications found.</p>
                            ) : (
                                <div className="table-scroll">
                                    <table>
                                        <thead>
                                        <tr>
                                            <th>Application ID</th>
                                            <th>Customer</th>
                                            <th>Loan amount</th>
                                            <th>Purpose</th>
                                            <th>Interest rate</th>
                                            <th>Tenure</th>
                                            <th>Status</th>
                                            <th>Created</th>
                                        </tr>
                                        </thead>
                                        <tbody>
                                        {loanApplications.map(application => {
                                            const customer = customers.find(c => c.id === application.customerId);
                                            const customerName = customer
                                                ? `${customer.firstName} ${customer.lastName}`
                                                : `Customer #${application.customerId}`;
                                            const statusLabel = (application.status || 'UNKNOWN').replaceAll('_', ' ');
                                            return (
                                                <tr key={application.id}>
                                                    <td className="id-cell">LN-{String(application.id).padStart(4, '0')}</td>
                                                    <td>
                                                        <div className="customer-cell">
                                                            <div className="avatar">{customerName.split(' ').map(part => part[0]).join('').slice(0, 2)}</div>
                                                            <div><b>{customerName}</b><small>Customer ID: {application.customerId}</small></div>
                                                        </div>
                                                    </td>
                                                    <td className="amount-cell">{Number(application.loanAmount).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })}</td>
                                                    <td>{application.loanPurpose || '—'}</td>
                                                    <td>{application.interestRate}%</td>
                                                    <td>{application.tenureMonths} months</td>
                                                    <td><Status status={statusLabel.charAt(0) + statusLabel.slice(1).toLowerCase()} /></td>
                                                    <td className="date-cell">{application.createdAt ? new Date(application.createdAt).toLocaleDateString('en-IN') : '—'}</td>
                                                </tr>
                                            );
                                        })}
                                        </tbody>
                                    </table>
                                </div>
                            )}
                        </section>
                    ) : active === 'Credit Scoring' ? (
                        <section className="panel applications-panel">
                            <div className="panel-header">
                                <div><h3>Credit Scoring Engine</h3><p>Generate a credit score using your backend scoring model</p></div>
                            </div>
                            <div style={{ padding: '24px', display: 'grid', gap: '16px', maxWidth: '560px' }}>
                                {customersLoading ? <p>Loading customers...</p> : customersError ? <p style={{ color: '#dc2626' }}>{customersError}</p> : (
                                    <>
                                        <label style={{ display: 'grid', gap: '8px', fontWeight: 600 }}>Select customer
                                            <select value={scoringCustomerId} onChange={e => { setScoringCustomerId(e.target.value); setScoreResult(null); }} style={{ padding: '12px', borderRadius: '8px', border: '1px solid #dbe2ee' }}>
                                                {customers.map(customer => <option key={customer.id} value={customer.id}>{[customer.firstName, customer.lastName].filter(Boolean).join(' ') || 'Customer'} — ID: {customer.id}</option>)}
                                            </select>
                                        </label>
                                        {profileChecking ? <p style={{ color: '#64748b' }}>Checking credit profile...</p> : latestCreditProfile ? (
                                            <div style={{ padding: '14px', border: '1px solid #bbf7d0', background: '#f0fdf4', borderRadius: '10px' }}>
                                                <b>Credit profile available</b><div style={{ fontSize: '13px', marginTop: '5px' }}>Latest profile date: {latestCreditProfile.asOfDate || 'N/A'} · Income: {Number(latestCreditProfile.monthlyIncome || 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })}</div>
                                            </div>
                                        ) : profileMissing && scoringCustomerId ? (
                                            <div style={{ border: '1px solid #fcd34d', background: '#fffbeb', borderRadius: '10px', padding: '16px', display: 'grid', gap: '12px' }}>
                                                <div><b>Credit profile required</b><p style={{ margin: '6px 0 0', fontSize: '13px' }}>This customer has no credit profile yet. Enter the customer's verified or synthetic-demo credit data below, then save it before scoring.</p></div>
                                                <form onSubmit={createCreditProfile} style={{ display: 'grid', gap: '12px' }}>
                                                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: '12px' }}>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Monthly income<input required type="number" min="0.01" step="0.01" value={creditProfileForm.monthlyIncome} onChange={e => setCreditProfileForm(v => ({ ...v, monthlyIncome: e.target.value }))} placeholder="75000" /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Monthly debt obligations<input required type="number" min="0" step="0.01" value={creditProfileForm.monthlyDebtObligations} onChange={e => setCreditProfileForm(v => ({ ...v, monthlyDebtObligations: e.target.value }))} placeholder="15000" /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Employment type<select value={creditProfileForm.employmentType} onChange={e => setCreditProfileForm(v => ({ ...v, employmentType: e.target.value }))}><option value="SALARIED">Salaried</option><option value="SELF_EMPLOYED">Self-employed</option><option value="UNEMPLOYED">Unemployed</option><option value="OTHER">Other</option></select></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Credit limit<input required type="number" min="0" step="0.01" value={creditProfileForm.revolvingCreditLimit} onChange={e => setCreditProfileForm(v => ({ ...v, revolvingCreditLimit: e.target.value }))} /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Credit balance<input required type="number" min="0" step="0.01" value={creditProfileForm.revolvingCreditBalance} onChange={e => setCreditProfileForm(v => ({ ...v, revolvingCreditBalance: e.target.value }))} /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Payments last 12 months<input required type="number" min="0" value={creditProfileForm.totalPaymentsLast12Months} onChange={e => setCreditProfileForm(v => ({ ...v, totalPaymentsLast12Months: e.target.value }))} /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>On-time payments<input required type="number" min="0" value={creditProfileForm.onTimePaymentsLast12Months} onChange={e => setCreditProfileForm(v => ({ ...v, onTimePaymentsLast12Months: e.target.value }))} /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Secured accounts<input required type="number" min="0" value={creditProfileForm.securedCreditAccounts} onChange={e => setCreditProfileForm(v => ({ ...v, securedCreditAccounts: e.target.value }))} /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Unsecured accounts<input required type="number" min="0" value={creditProfileForm.unsecuredCreditAccounts} onChange={e => setCreditProfileForm(v => ({ ...v, unsecuredCreditAccounts: e.target.value }))} /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Credit history (months)<input required type="number" min="0" value={creditProfileForm.creditHistoryMonths} onChange={e => setCreditProfileForm(v => ({ ...v, creditHistoryMonths: e.target.value }))} /></label>
                                                        <label style={{ display: 'grid', gap: '5px' }}>Profile date<input required type="date" value={creditProfileForm.asOfDate} onChange={e => setCreditProfileForm(v => ({ ...v, asOfDate: e.target.value }))} /></label>
                                                    </div>
                                                    <button className="primary-button" type="submit" disabled={profileSubmitting}><Plus size={16} /> {profileSubmitting ? 'Saving profile...' : 'Save Credit Profile'}</button>
                                                </form>
                                            </div>
                                        ) : null}
                                        <button className="primary-button" onClick={generateCreditScore} disabled={!scoringCustomerId || scoringLoading || profileChecking || !latestCreditProfile}>
                                            <Gauge size={16} /> {scoringLoading ? 'Calculating score...' : 'Generate Credit Score'}
                                        </button>
                                    </>
                                )}
                                {profileError && <p style={{ color: '#dc2626' }}>{profileError}</p>}
                                {profileSuccess && <p style={{ color: '#15803d' }}>{profileSuccess}</p>}
                                {scoringError && <p style={{ color: '#dc2626' }}>{scoringError}</p>}
                                {scoreResult && (
                                    <div style={{ border: '1px solid #e2e8f0', borderRadius: '12px', padding: '20px', display: 'grid', gap: '12px' }}>
                                        <h3 style={{ margin: 0 }}>Scoring Result</h3>
                                        {Object.entries(scoreResult).map(([key, value]) => (
                                            <div key={key} style={{ display: 'flex', justifyContent: 'space-between', gap: '16px', borderBottom: '1px solid #eef2f7', padding: '8px 0' }}>
                                                <b>{key.replace(/([A-Z])/g, ' $1').replace(/^./, c => c.toUpperCase())}</b>
                                                <span style={{ textAlign: 'right' }}>{typeof value === 'object' && value !== null ? JSON.stringify(value) : String(value)}</span>
                                            </div>
                                        ))}
                                    </div>
                                )}
                            </div>
                        </section>
                    ) : active === 'Eligibility Decisions' ? (
                        <section className="panel applications-panel">
                            <div className="panel-header">
                                <div><h3>Loan Eligibility Evaluation</h3><p>Evaluate a loan application using the backend eligibility rules</p></div>
                                <span className="status approved">{loanApplications.length} applications</span>
                            </div>
                            <div style={{ padding: '24px', display: 'grid', gap: '16px', maxWidth: '760px' }}>
                                {loansLoading ? <p>Loading applications...</p> : loansError ? <p style={{ color: '#dc2626' }}>{loansError}</p> : loanApplications.length === 0 ? <p>No loan applications available. Create an application first.</p> : (
                                    <>
                                        <label style={{ display: 'grid', gap: '8px', fontWeight: 600 }}>Select loan application
                                            <select value={eligibilityLoanId} onChange={e => { setEligibilityLoanId(e.target.value); setEligibilityResult(null); setEligibilityError(''); }} style={{ padding: '12px', borderRadius: '8px', border: '1px solid #dbe2ee' }}>
                                                <option value="">Select application</option>
                                                {loanApplications.map(app => {
                                                    const customer = customers.find(c => c.id === app.customerId);
                                                    const name = customer ? ([customer.firstName, customer.lastName].filter(Boolean).join(' ') || `Customer #${app.customerId}`) : `Customer #${app.customerId}`;
                                                    return <option key={app.id} value={app.id}>Application #{app.id} — {name} — ₹{Number(app.loanAmount).toLocaleString('en-IN')}</option>;
                                                })}
                                            </select>
                                        </label>
                                        <button className="primary-button" onClick={evaluateEligibility} disabled={!eligibilityLoanId || eligibilityLoading || eligibilityHistoryLoading || !!eligibilityResult}>
                                            <ShieldCheck size={16} /> {eligibilityLoading ? 'Evaluating...' : eligibilityHistoryLoading ? 'Checking Existing Decision...' : eligibilityResult ? 'Already Evaluated' : 'Evaluate Eligibility'}
                                        </button>
                                        {eligibilityResult && <div style={{ border: '1px solid #dbeafe', background: '#eff6ff', color: '#1e40af', borderRadius: '8px', padding: '12px' }}>✓ Already evaluated — current decision status: <strong>{String(eligibilityResult.decision || 'UNKNOWN').replaceAll('_', ' ')}</strong>. This application cannot be evaluated again.</div>}
                                    </>
                                )}
                                {eligibilityError && <div style={{ color: '#dc2626', margin: 0, display: 'grid', gap: '10px' }}><p style={{ margin: 0 }}>{eligibilityError}</p>{eligibilityError.includes('no credit profile') && <button className="primary-button" onClick={() => { const selected = loanApplications.find(app => String(app.id) === String(eligibilityLoanId)); if (selected?.customerId) setScoringCustomerId(String(selected.customerId)); setActive('Credit Scoring'); }}>Create Credit Profile in Credit Scoring</button>}</div>}
                                {eligibilityResult && (
                                    <div style={{ border: '1px solid #e2e8f0', borderRadius: '12px', padding: '20px', display: 'grid', gap: '14px' }}>
                                        <h3 style={{ margin: 0 }}>Eligibility Result</h3>
                                        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px', flexWrap: 'wrap' }}>
                                            <strong style={{ fontSize: '24px' }}>{String(eligibilityResult.decision || 'UNKNOWN').replaceAll('_', ' ')}</strong>
                                            <span className={`status ${(eligibilityResult.decision || '').toLowerCase().replaceAll('_', '-')}`}>{eligibilityResult.decision}</span>
                                        </div>
                                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: '12px' }}>
                                            <div><small>Credit score</small><h2 style={{ margin: '6px 0' }}>{eligibilityResult.creditScore ?? 'N/A'}</h2></div>
                                            <div><small>Risk category</small><h3 style={{ margin: '6px 0' }}>{eligibilityResult.creditRiskCategory ?? 'N/A'}</h3></div>
                                            <div><small>Debt-to-income ratio</small><h3 style={{ margin: '6px 0' }}>{eligibilityResult.debtToIncomeRatio != null ? `${eligibilityResult.debtToIncomeRatio}%` : 'N/A'}</h3></div>
                                            <div><small>Rule version</small><h3 style={{ margin: '6px 0' }}>{eligibilityResult.ruleVersion ?? 'N/A'}</h3></div>
                                        </div>
                                        <div><b>Decision reasons</b><ul style={{ marginTop: '8px' }}>{(eligibilityResult.reasons || []).map((reason, index) => <li key={index}>{String(reason).replaceAll('_', ' ')}</li>)}</ul></div>
                                    </div>
                                )}
                            </div>
                        </section>
                    ) : active === 'Decision History' ? (
                        <section className="panel applications-panel">
                            <div className="panel-header">
                                <div><h3>Eligibility Decision History</h3><p>Audit trail of previous evaluations for a loan application</p></div>
                            </div>
                            <div style={{ padding: '24px', display: 'grid', gap: '18px' }}>
                                {loansLoading ? <p>Loading loan applications...</p> : loansError ? <p style={{ color: '#dc2626' }}>{loansError}</p> : loanApplications.length === 0 ? <p>No loan applications available.</p> : (
                                    <label style={{ display: 'grid', gap: '8px', fontWeight: 600, maxWidth: '720px' }}>Select loan application
                                        <select value={historyLoanId} onChange={e => setHistoryLoanId(e.target.value)} style={{ padding: '12px', borderRadius: '8px', border: '1px solid #dbe2ee' }}>
                                            <option value="">Select application</option>
                                            {loanApplications.map(app => {
                                                const customer = customers.find(c => c.id === app.customerId);
                                                const name = customer ? ([customer.firstName, customer.lastName].filter(Boolean).join(' ') || `Customer #${app.customerId}`) : `Customer #${app.customerId}`;
                                                return <option key={app.id} value={app.id}>Application #{app.id} — {name} — ₹{Number(app.loanAmount).toLocaleString('en-IN')}</option>;
                                            })}
                                        </select>
                                    </label>
                                )}
                                {historyLoading && <p>Loading decision history...</p>}
                                {historyError && <p style={{ color: '#dc2626' }}>{historyError}</p>}
                                {!historyLoading && !historyError && historyLoanId && decisionHistory.length === 0 && <p>No decision history found for this application. Evaluate eligibility first to create a history record.</p>}
                                {decisionHistory.map(item => {
                                    const decision = String(item.decision || 'UNKNOWN');
                                    const statusClass = decision.toLowerCase().replaceAll('_', '-');
                                    return (
                                        <article key={item.id} style={{ border: '1px solid #e2e8f0', borderRadius: '12px', padding: '18px', display: 'grid', gap: '14px' }}>
                                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px' }}>
                                                <div><h3 style={{ margin: 0 }}>Decision #{item.id}</h3><small>{item.evaluatedAt ? new Date(item.evaluatedAt).toLocaleString('en-IN') : 'Timestamp unavailable'}</small></div>
                                                <span className={`status ${statusClass}`}>{decision.replaceAll('_', ' ')}</span>
                                            </div>
                                            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: '12px' }}>
                                                <div><small>Credit score</small><h2 style={{ margin: '6px 0' }}>{item.creditScore ?? 'N/A'}</h2></div>
                                                <div><small>Risk category</small><h3 style={{ margin: '6px 0' }}>{item.creditRiskCategory ?? 'N/A'}</h3></div>
                                                <div><small>Debt-to-income ratio</small><h3 style={{ margin: '6px 0' }}>{item.debtToIncomeRatio != null ? `${item.debtToIncomeRatio}%` : 'N/A'}</h3></div>
                                                <div><small>Rule version</small><h3 style={{ margin: '6px 0' }}>{item.ruleVersion ?? 'N/A'}</h3></div>
                                            </div>
                                            <div><b>Decision reasons</b><ul style={{ marginTop: '8px' }}>{(item.reasons || []).map((reason, index) => <li key={index}>{String(reason).replaceAll('_', ' ')}</li>)}</ul></div>
                                        </article>
                                    );
                                })}
                            </div>
                        </section>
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
                    ) : active === 'Settings' ? (
                        <section className="panel applications-panel">
                            <div className="panel-header">
                                <div>
                                    <h3>Settings</h3>
                                    <p>Account and workspace information</p>
                                </div>
                            </div>
                            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: '16px', padding: '8px 20px 24px' }}>
                                <div className="panel" style={{ padding: '20px' }}>
                                    <h3 style={{ marginTop: 0 }}>Account</h3>
                                    <p><b>Email</b></p>
                                    <p>{user.email || '—'}</p>
                                    <p><b>Role</b></p>
                                    <p>{user.role || 'Authenticated user'}</p>
                                </div>
                                <div className="panel" style={{ padding: '20px' }}>
                                    <h3 style={{ marginTop: 0 }}>Workspace</h3>
                                    <p><b>Environment</b></p>
                                    <p>Demo environment</p>
                                    <p><b>Data notice</b></p>
                                    <p>Illustrative demo data. Not real credit bureau information.</p>
                                </div>
                            </div>
                            <div style={{ padding: '0 20px 20px' }}>
                                <button className="secondary-button" onClick={() => setActive(isCustomer ? 'Customer Portal' : 'Overview')}>Back to overview</button>
                            </div>
                        </section>
                    ) : (
                        <section className="panel placeholder-panel">
                            <div className="placeholder-icon"><Sparkles size={23} /></div>
                            <h2>{active}</h2>
                            <p>This workspace is designed. Next, we'll connect it to your existing Spring Boot APIs and make each action functional.</p>
                            <div className="placeholder-actions">
                                <button className="primary-button" onClick={() => setActive(isCustomer ? 'Customer Portal' : 'Overview')}>Back to overview</button>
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
    if (score == null || Number.isNaN(Number(score))) {
        return <span className="muted">N/A</span>;
    }

    return (
        <div className="score-cell">
      <span className={`score-number ${score >= 750 ? 'high' : score >= 650 ? 'medium' : 'low'}`}>
        {score}
      </span>
            <div className="score-track">
                <span style={{ width: `${Math.max(0, Math.min(100, (score - 300) / 6))}%` }} />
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