import { Fragment, useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { LayoutDashboard, Users, FileText, Gauge, ShieldCheck, History, Settings, Search, Bell, ArrowUpRight, CircleCheck, Plus, MoreHorizontal, Menu, Sparkles, Wallet, Activity, SlidersHorizontal, LogOut, LockKeyhole, X } from 'lucide-react';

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

function getJwtClaims(token) {
  try {
    const payload = token?.split('.')?.[1];
    if (!payload) return {};
    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/');
    return JSON.parse(decodeURIComponent(atob(normalized).split('').map(char => `%${char.charCodeAt(0).toString(16).padStart(2, '0')}`).join('')));
  } catch {
    return {};
  }
}

function getDisplayName(user, token) {
  const claims = getJwtClaims(token);
  const explicitName = user?.displayName || user?.name || claims.name || claims.fullName || claims.preferred_username;
  if (explicitName) return String(explicitName).trim();
  const localPart = (user?.email || claims.sub || '').split('@')[0];
  return localPart.replace(/[._-]+/g, ' ').replace(/\b\w/g, char => char.toUpperCase()) || 'there';
}

function getGreeting(date = new Date()) {
  const hour = date.getHours();
  if (hour >= 5 && hour < 12) return 'Good morning';
  if (hour >= 12 && hour < 17) return 'Good afternoon';
  return 'Good evening';
}

function getYesterdayDateInputValue(date = new Date()) {
  const yesterday = new Date(date.getFullYear(), date.getMonth(), date.getDate() - 1);
  const year = yesterday.getFullYear();
  const month = String(yesterday.getMonth() + 1).padStart(2, '0');
  const day = String(yesterday.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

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
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const [readNotificationIds, setReadNotificationIds] = useState(() => {
    try { return JSON.parse(localStorage.getItem('loanengine_read_notifications') || '[]'); }
    catch { return []; }
  });
  const [query, setQuery] = useState('');
  const [customers, setCustomers] = useState([]);
  const [customersLoading, setCustomersLoading] = useState(false);
  const [customersError, setCustomersError] = useState('');
  const [loanApplications, setLoanApplications] = useState([]);

  const pendingEligibilityApplications = loanApplications.filter(
      app => String(app.status || '').toUpperCase() === 'PENDING'
  );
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
  const [dashboardHistoryFailures, setDashboardHistoryFailures] = useState(0);
  const [dashboardLastUpdated, setDashboardLastUpdated] = useState(null);
  const [dashboardStatusFilter, setDashboardStatusFilter] = useState('ALL');
  const [dashboardPeriod, setDashboardPeriod] = useState('12M');
  const [myApplications, setMyApplications] = useState([]);
  const [myApplicationsLoading, setMyApplicationsLoading] = useState(false);
  const [myApplicationsError, setMyApplicationsError] = useState('');
  const [customerFormOpen, setCustomerFormOpen] = useState(false);
  const [customerForm, setCustomerForm] = useState({ loanAmount: '', interestRate: '10.5', tenureMonths: '36', loanPurpose: '' });
  const [customerSubmitting, setCustomerSubmitting] = useState(false);
  const [customerFormError, setCustomerFormError] = useState('');
  const [customerFormSuccess, setCustomerFormSuccess] = useState('');
  const [expandedCustomerApplicationId, setExpandedCustomerApplicationId] = useState(null);
  const [reviewDialog, setReviewDialog] = useState(null);
  const [selectedLoanDetailsId, setSelectedLoanDetailsId] = useState(null);

  useEffect(() => {
    if (active !== 'Loan Applications' || selectedLoanDetailsId == null) return;
    const frame = requestAnimationFrame(() => {
      document.getElementById(`loan-application-details-${selectedLoanDetailsId}`)
        ?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    });
    return () => cancelAnimationFrame(frame);
  }, [active, selectedLoanDetailsId]);
  const [reviewAction, setReviewAction] = useState('START_REVIEW');
  const [reviewNotes, setReviewNotes] = useState('');
  const [reviewSubmitting, setReviewSubmitting] = useState(false);
  const [reviewDialogError, setReviewDialogError] = useState('');
  const [reviewNotice, setReviewNotice] = useState('');
  const [auditDialog, setAuditDialog] = useState(null);
  const [auditLoading, setAuditLoading] = useState(false);
  const [auditError, setAuditError] = useState('');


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

    const loanAmount = Number(customerForm.loanAmount);
    const interestRate = Number(customerForm.interestRate);
    const tenureMonths = Number(customerForm.tenureMonths);
    const loanPurpose = customerForm.loanPurpose.trim();

    if (!Number.isFinite(loanAmount) || loanAmount <= 0) {
      setCustomerFormError('Enter a valid loan amount greater than zero.');
      return;
    }
    if (!Number.isFinite(interestRate) || interestRate < 0 || interestRate > 100) {
      setCustomerFormError('Enter an annual interest rate between 0 and 100%.');
      return;
    }
    if (!Number.isInteger(tenureMonths) || tenureMonths < 1 || tenureMonths > 600) {
      setCustomerFormError('Enter a whole-number tenure between 1 and 600 months.');
      return;
    }
    if (!loanPurpose || loanPurpose.length > 255) {
      setCustomerFormError('Enter a loan purpose using 1 to 255 characters.');
      return;
    }

    setCustomerSubmitting(true);
    try {
      const payload = {
        loanAmount,
        interestRate,
        tenureMonths,
        loanPurpose,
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

  function openHumanReview(application) {
    const currentStatus = String(application.status || '').toUpperCase();
    if (!['PENDING', 'UNDER_REVIEW'].includes(currentStatus)) return;
    setReviewDialog(application);
    setReviewAction(currentStatus === 'PENDING' ? 'START_REVIEW' : 'APPROVE');
    setReviewNotes('');
    setReviewDialogError('');
  }

  async function submitHumanReview() {
    if (!reviewDialog) return;
    const notes = reviewNotes.trim();
    if (notes.length < 10) {
      setReviewDialogError('Please enter review notes with at least 10 characters.');
      return;
    }
    if (notes.length > 2000) {
      setReviewDialogError('Review notes cannot exceed 2,000 characters.');
      return;
    }

    setReviewSubmitting(true);
    setReviewDialogError('');
    try {
      await loanApi.submitReview(reviewDialog.id, reviewAction, notes);
      const nextStatus = reviewAction === 'START_REVIEW'
          ? 'UNDER_REVIEW'
          : reviewAction === 'APPROVE' ? 'APPROVED' : 'REJECTED';
      setLoanApplications(previous => previous.map(item =>
          String(item.id) === String(reviewDialog.id) ? { ...item, status: nextStatus } : item
      ));
      setReviewNotice(`Application #${reviewDialog.id} moved to ${nextStatus.replaceAll('_', ' ')} successfully.`);
      setReviewDialog(null);
      setReviewNotes('');
    } catch (error) {
      setReviewDialogError(error.message || 'Unable to submit the review action.');
    } finally {
      setReviewSubmitting(false);
    }
  }

  async function showReviewAudit(application) {
    setAuditDialog({ application, records: [] });
    setAuditLoading(true);
    setAuditError('');
    try {
      const records = await loanApi.reviewHistory(application.id);
      setAuditDialog({ application, records: Array.isArray(records) ? records : [] });
    } catch (error) {
      setAuditError(error.message || 'Unable to load review audit history.');
    } finally {
      setAuditLoading(false);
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
          if (active === 'Eligibility Decisions') {
            const pendingApplications = loadedApplications.filter(
                app => String(app.status || '').toUpperCase() === 'PENDING'
            );
            const currentSelectionIsPending = pendingApplications.some(
                app => String(app.id) === String(eligibilityLoanId)
            );

            if (!currentSelectionIsPending) {
              setEligibilityLoanId(
                  pendingApplications.length ? String(pendingApplications[0].id) : ''
              );
              setEligibilityResult(null);
              setEligibilityError('');
            }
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
    setDashboardHistoryFailures(0);
    Promise.all([loanApi.getAll(), customerApi.getAll()])
        .then(async ([loanData, customerData]) => {
          const loadedLoans = Array.isArray(loanData) ? loanData : [];
          const loadedCustomers = Array.isArray(customerData) ? customerData : [];
          const historyResponses = await Promise.allSettled(
              loadedLoans.map(application => loanApi.history(application.id))
          );
          const failedHistoryRequests = historyResponses.filter(result => result.status === 'rejected').length;
          const decisions = historyResponses.flatMap((result, index) =>
              result.status === 'fulfilled' && Array.isArray(result.value?.history)
                  ? result.value.history.map(decision => ({ ...decision, applicationId: loadedLoans[index].id }))
                  : []
          );
          if (!cancelled) {
            setLoanApplications(loadedLoans);
            setCustomers(loadedCustomers);
            setDashboardDecisions(decisions);
            setDashboardHistoryFailures(failedHistoryRequests);
            setDashboardLastUpdated(new Date());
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

  const latestDecisionByApplication = new Map();
  dashboardDecisions.forEach(decision => {
    const applicationId = decision.applicationId ?? decision.loanApplicationId;
    if (applicationId == null) return;
    const current = latestDecisionByApplication.get(String(applicationId));
    const decisionDate = new Date(decision.evaluatedAt || decision.createdAt || 0).getTime();
    const currentDate = current ? new Date(current.evaluatedAt || current.createdAt || 0).getTime() : -1;
    if (!current || decisionDate >= currentDate) latestDecisionByApplication.set(String(applicationId), decision);
  });
  const latestDecisions = Array.from(latestDecisionByApplication.values());

  const dashboardRows = loanApplications.map(application => {
    const customer = customers.find(c => String(c.id) === String(application.customerId));
    const customerName = customer ? ([customer.firstName, customer.lastName].filter(Boolean).join(' ') || `Customer #${application.customerId}`) : `Customer #${application.customerId}`;
    const latestDecision = latestDecisionByApplication.get(String(application.id));
    const applicationStatus = String(application.status || 'PENDING').trim().toUpperCase();
    const latestDecisionStatus = String(latestDecision?.decision || '').trim().toUpperCase();

    // The loan application's persisted status is authoritative. A historical
    // MANUAL_REVIEW decision must not overwrite a later human APPROVED/REJECTED status.
    const normalizedStatus =
        applicationStatus === 'UNDER_REVIEW' && latestDecisionStatus === 'MANUAL_REVIEW'
            ? 'MANUAL_REVIEW'
            : applicationStatus;

    const statusLabels = {
      PENDING: 'Pending',
      UNDER_REVIEW: 'Under review',
      MANUAL_REVIEW: 'Manual review',
      APPROVED: 'Approved',
      REJECTED: 'Rejected',
      CANCELLED: 'Cancelled',
    };

    return {
      applicationId: application.id,
      id: `LN-${String(application.id).padStart(4, '0')}`,
      customer: customerName,
      initials: customerName.split(' ').map(part => part[0]).join('').slice(0, 2),
      amount: Number(application.loanAmount || 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }),
      purpose: application.loanPurpose || '—',
      score: latestDecision?.creditScore ?? null,
      status: statusLabels[normalizedStatus] || normalizedStatus.replaceAll('_', ' ').toLowerCase().replace(/^\w/, c => c.toUpperCase()),
      statusKey: normalizedStatus,
      date: application.createdAt ? new Date(application.createdAt).toLocaleDateString('en-IN') : '—',
      createdAt: application.createdAt,
    };
  }).sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0));

  // In-app notifications are derived from existing API data; no backend endpoint is assumed.
  const notificationItems = (isCustomer
      ? myApplications.map(application => {
          const status = String(application.status || 'PENDING').toUpperCase();
          const labels = {
            PENDING: ['Application received', 'Your application is awaiting review.', 'info'],
            UNDER_REVIEW: ['Application under review', 'Your application is being reviewed.', 'warning'],
            APPROVED: ['Application approved', 'Your loan application has been approved.', 'success'],
            REJECTED: ['Application decision updated', 'Your loan application was rejected.', 'danger'],
          };
          const detail = labels[status];
          if (!detail) return null;
          return { id: `customer-${application.id}-${status}`, applicationId: application.id,
            title: detail[0], message: `${detail[1]} Application #${application.id}.`,
            tone: detail[2], date: application.updatedAt || application.createdAt || null };
        }).filter(Boolean)
      : [
          ...loanApplications.filter(application => ['PENDING', 'UNDER_REVIEW'].includes(String(application.status || '').toUpperCase()))
            .map(application => ({
              id: `staff-${application.id}-${String(application.status || 'PENDING').toUpperCase()}`,
              applicationId: application.id,
              title: String(application.status || '').toUpperCase() === 'UNDER_REVIEW' ? 'Review in progress' : 'Application needs review',
              message: `Loan application #${application.id} · ${application.loanPurpose || 'Loan application'}`,
              tone: String(application.status || '').toUpperCase() === 'UNDER_REVIEW' ? 'warning' : 'info',
              date: application.updatedAt || application.createdAt || null,
            })),
          ...latestDecisions.map(decision => {
            const applicationId = decision.applicationId ?? decision.loanApplicationId;
            const decisionName = String(decision.decision || 'Decision').replaceAll('_', ' ').toLowerCase();
            return {
              id: `decision-${decision.id ?? `${applicationId}-${decision.evaluatedAt || decision.createdAt || ''}`}`,
              applicationId, title: 'Eligibility decision recorded',
              message: `Application #${applicationId}: ${decisionName}.`,
              tone: decisionName === 'approved' ? 'success' : decisionName === 'rejected' ? 'danger' : 'warning',
              date: decision.evaluatedAt || decision.createdAt || null,
            };
          }),
        ]).filter(item => item.applicationId != null)
      .sort((a, b) => new Date(b.date || 0) - new Date(a.date || 0)).slice(0, 30);
  const unreadNotificationCount = notificationItems.filter(item => !readNotificationIds.includes(item.id)).length;

  function markNotificationsRead(ids = notificationItems.map(item => item.id)) {
    setReadNotificationIds(current => {
      const next = Array.from(new Set([...current, ...ids]));
      localStorage.setItem('loanengine_read_notifications', JSON.stringify(next));
      return next;
    });
  }

  function openNotification(item) {
    setNotificationsOpen(false);
    markNotificationsRead([item.id]);
    if (isCustomer) {
      setActive('Customer Portal');
      setExpandedCustomerApplicationId(item.applicationId);
    } else {
      setSelectedLoanDetailsId(item.applicationId);
      setActive('Loan Application Details');
    }
  }

  const periodStart = (() => {
    const date = new Date();
    if (dashboardPeriod === '30D') date.setDate(date.getDate() - 30);
    else if (dashboardPeriod === '90D') date.setDate(date.getDate() - 90);
    else if (dashboardPeriod === '12M') date.setMonth(date.getMonth() - 12);
    else return null;
    return date;
  })();
  const periodRows = dashboardRows.filter(row => {
    if (!periodStart) return true;
    if (!row.createdAt) return false;

    const createdAt = new Date(row.createdAt);
    return Number.isFinite(createdAt.getTime()) && createdAt >= periodStart;
  });
  const filtered = periodRows.filter(row =>
      `${row.customer} ${row.id} ${row.purpose}`.toLowerCase().includes(query.toLowerCase()) &&
      (dashboardStatusFilter === 'ALL' || row.statusKey === dashboardStatusFilter)
  );

  // Portfolio distribution must use every application's persisted current status.
  // Decision history is useful for score/audit details, but it can be absent for
  // pending applications and must not determine the portfolio total.
  const decisionCounts = dashboardRows.reduce((counts, application) => {
    const key = application.statusKey;
    if (key === 'APPROVED') counts.approved += 1;
    else if (key === 'REJECTED') counts.rejected += 1;
    else if (key === 'MANUAL_REVIEW') counts.manualReview += 1;
    else if (key === 'PENDING') counts.pending += 1;
    else if (key === 'UNDER_REVIEW') counts.underReview += 1;
    else if (key === 'CANCELLED') counts.cancelled += 1;
    else counts.other += 1;
    return counts;
  }, { approved: 0, rejected: 0, manualReview: 0, pending: 0, underReview: 0, cancelled: 0, other: 0 });
  const totalDecisions = dashboardRows.length;
  const decisionSegments = [
    { key: 'approved', color: '#35b27b' },
    { key: 'manualReview', color: '#f1b54b' },
    { key: 'rejected', color: '#e36c6d' },
    { key: 'pending', color: '#7b9bd1' },
    { key: 'underReview', color: '#8b78c6' },
    { key: 'cancelled', color: '#9aa4b2' },
    { key: 'other', color: '#64748b' },
  ];
  let decisionSegmentEnd = 0;
  const decisionGradient = decisionSegments.map(segment => {
    const start = decisionSegmentEnd;
    decisionSegmentEnd += totalDecisions ? decisionCounts[segment.key] / totalDecisions * 100 : 0;
    return `${segment.color} ${start}% ${decisionSegmentEnd}%`;
  }).join(', ');
  const decisionDonutStyle = { background: totalDecisions ? `conic-gradient(${decisionGradient})` : 'conic-gradient(#e9edf3 0 100%)' };
  const approvalRate = totalDecisions ? (decisionCounts.approved / totalDecisions * 100).toFixed(1) : '0.0';
  const decisionLegend = [
    { key: 'approved', label: 'Approved', color: 'green' },
    { key: 'manualReview', label: 'Manual review', color: 'amber' },
    { key: 'rejected', label: 'Rejected', color: 'red' },
    { key: 'pending', label: 'Pending', color: 'blue' },
    { key: 'underReview', label: 'Under review', color: 'purple' },
    { key: 'cancelled', label: 'Cancelled', color: 'grey' },
    { key: 'other', label: 'Other', color: 'slate' },
  ].filter(item => decisionCounts[item.key] > 0 || ['approved', 'manualReview', 'rejected', 'pending'].includes(item.key));
  const scoredLatestDecisions = latestDecisions.filter(d => d.creditScore != null);
  const averageScore = scoredLatestDecisions.length
      ? Math.round(scoredLatestDecisions.reduce((sum, d) => sum + Number(d.creditScore), 0) / scoredLatestDecisions.length)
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
  const applicationsLast12Months = monthlyApplicationCounts.reduce(
      (total, item) => total + item.count,
      0
  );
  const maxMonthlyCount = Math.max(1, ...monthlyApplicationCounts.map(item => item.count));

  if (!token) {
    return (
        <AuthScreen
            onAuthenticated={(response) => {
              setToken(response.accessToken);
              setAuthToken(response.accessToken);

              setUser({
                email: response.email,
                role: response.role,
                displayName: response.name || response.fullName || ''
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
                        className={`nav-item ${(active === label || (label === 'Loan Applications' && active === 'Loan Application Details')) ? 'active' : ''}`}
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

            {active !== 'Loan Application Details' && (
                <>
                  <button
                      className={`nav-item ${active === 'Settings' ? 'active' : ''}`}
                      onClick={() => {
                        setActive('Settings');
                        setMobile(false);
                      }}
                  >
                    <Settings size={18} />
                    <span>Settings & Profile</span>
                  </button>

                  {!isCustomer && <div className="help-card">
                    <div className="help-icon">
                      <Sparkles size={17} />
                    </div>

                    <b>Decision intelligence</b>

                    <p>
                      Transparent, explainable lending decisions.
                    </p>

                    <button type="button" onClick={() => setActive('Eligibility Decisions')}>
                      Explore engine
                      <ArrowUpRight size={14} />
                    </button>
                  </div>}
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

              <div className="notification-anchor">
                <button type="button" className={`icon-button notification-trigger ${notificationsOpen ? 'active' : ''}`}
                    title="Notifications" aria-label={`Notifications${unreadNotificationCount ? `, ${unreadNotificationCount} unread` : ''}`}
                    aria-expanded={notificationsOpen} onClick={() => setNotificationsOpen(open => !open)}>
                  <Bell size={18} />
                  {unreadNotificationCount > 0 && <span className="notification-count">{unreadNotificationCount > 9 ? '9+' : unreadNotificationCount}</span>}
                </button>
                {notificationsOpen && (
                  <>
                    <button className="notification-dismiss-layer" aria-label="Close notifications" onClick={() => setNotificationsOpen(false)} />
                    <section className="notification-panel" aria-label="Notification center">
                      <div className="notification-panel-header">
                        <div><b>Notifications</b><span>{unreadNotificationCount} unread</span></div>
                        <button type="button" onClick={() => markNotificationsRead()} disabled={unreadNotificationCount === 0}>Mark all read</button>
                      </div>
                      <div className="notification-list">
                        {notificationItems.length === 0 ? (
                          <div className="notification-empty"><Bell size={20} /><b>You're all caught up</b><span>New application activity will appear here.</span></div>
                        ) : notificationItems.map(item => (
                          <button type="button" key={item.id} className={`notification-item ${readNotificationIds.includes(item.id) ? 'read' : 'unread'}`} onClick={() => openNotification(item)}>
                            <span className={`notification-tone ${item.tone}`} />
                            <span className="notification-copy"><b>{item.title}</b><span>{item.message}</span><small>{item.date ? new Date(item.date).toLocaleString('en-IN') : 'Date unavailable'}</small></span>
                            {!readNotificationIds.includes(item.id) && <i className="notification-unread-dot" />}
                          </button>
                        ))}
                      </div>
                    </section>
                  </>
                )}
              </div>

              <div className="top-avatar" title={getDisplayName(user, token)}>
                {getDisplayName(user, token).split(' ').map(part => part[0]).join('').slice(0, 2).toUpperCase()}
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
                  {new Date().toLocaleDateString('en-IN', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' }).toUpperCase()}
                </div>

                <h1>
                  {active === 'Overview'
                      ? `${getGreeting()}, ${getDisplayName(user, token)}`
                      : active}
                </h1>

                <p>
                  {active === 'Overview'
                      ? `${String(user.role || 'Authenticated user').replaceAll('_', ' ')} · Here’s your lending portfolio at a glance.`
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
                            <input type="number" min="0.01" step="0.01" inputMode="decimal" autoComplete="off" value={customerForm.loanAmount} onChange={e => setCustomerForm({...customerForm, loanAmount:e.target.value})} required />
                          </label>
                          <label>Annual interest rate (%)
                            <input type="number" min="0" max="100" step="0.01" inputMode="decimal" autoComplete="off" value={customerForm.interestRate} onChange={e => setCustomerForm({...customerForm, interestRate:e.target.value})} required />
                          </label>
                          <label>Tenure (months)
                            <input type="number" min="1" max="600" step="1" inputMode="numeric" autoComplete="off" value={customerForm.tenureMonths} onChange={e => setCustomerForm({...customerForm, tenureMonths:e.target.value})} required />
                          </label>
                          <label>Loan purpose
                            <input type="text" maxLength="255" autoComplete="off" value={customerForm.loanPurpose} onChange={e => setCustomerForm({...customerForm, loanPurpose:e.target.value})} placeholder="e.g. Home renovation" required />
                          </label>
                        </div>
                        <div className="portal-form-actions">
                          <button type="button" className="secondary-button" onClick={() => setCustomerFormOpen(false)}>Cancel</button>
                          <button type="submit" className="primary-button" disabled={customerSubmitting}>{customerSubmitting ? 'Submitting…' : 'Submit application'}</button>
                        </div>
                      </form>
                  )}

                  {!myApplicationsLoading && !myApplicationsError && (
                    <div className="customer-dashboard-summary">
                      {[
                        { label: 'Total applications', value: myApplications.length },
                        { label: 'Pending', value: myApplications.filter(a => String(a.status || '').toUpperCase() === 'PENDING').length },
                        { label: 'Under review', value: myApplications.filter(a => String(a.status || '').toUpperCase() === 'UNDER_REVIEW').length },
                        { label: 'Approved', value: myApplications.filter(a => String(a.status || '').toUpperCase() === 'APPROVED').length },
                      ].map(item => <div className="customer-summary-card" key={item.label}><span>{item.label}</span><strong>{item.value}</strong></div>)}
                    </div>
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
                                        <button
                                          type="button"
                                          className="portal-application-details-toggle"
                                          aria-expanded={String(expandedCustomerApplicationId) === String(application.id)}
                                          aria-controls={`customer-application-details-${application.id}`}
                                          onClick={() => setExpandedCustomerApplicationId(current =>
                                            String(current) === String(application.id) ? null : application.id
                                          )}
                                        >
                                          {String(expandedCustomerApplicationId) === String(application.id) ? 'Hide details' : 'View details'}
                                        </button>
                                        {String(expandedCustomerApplicationId) === String(application.id) && (
                                          <div className="portal-application-details" id={`customer-application-details-${application.id}`}>
                                            <div><span>Application ID</span><strong>#{application.id}</strong></div>
                                            <div><span>Current status</span><strong>{String(application.status || 'PENDING').replaceAll('_', ' ')}</strong></div>
                                            <div><span>Loan purpose</span><strong>{application.loanPurpose || 'Not provided'}</strong></div>
                                            <div><span>Requested amount</span><strong>{Number(application.loanAmount || 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 })}</strong></div>
                                            <div><span>Interest rate</span><strong>{application.interestRate != null ? `${application.interestRate}% per year` : 'Not available'}</strong></div>
                                            <div><span>Repayment tenure</span><strong>{application.tenureMonths != null ? `${application.tenureMonths} months` : 'Not available'}</strong></div>
                                            <div><span>Submitted on</span><strong>{application.createdAt ? new Date(application.createdAt).toLocaleString('en-IN') : 'Not available'}</strong></div>
                                          </div>
                                        )}
                                      </article>
                                  ))}
                                </div>}
                  </div>
                  <p className="portal-disclaimer">Demo environment · Loan application status is subject to review. Illustrative data only.</p>
                </section>
            ) : active === 'Overview' ? (

                <>

                  <div className="dashboard-meta-row">
                    <span><i className="live-dot" /> Backend data</span>
                    <span>Last updated: {dashboardLastUpdated ? dashboardLastUpdated.toLocaleTimeString('en-IN') : '—'}</span>
                  </div>
                  {dashboardLoading && <p className="dashboard-message">Loading live dashboard data…</p>}
                  {dashboardError && <p className="dashboard-message error">{dashboardError}</p>}
                  {!dashboardLoading && dashboardHistoryFailures > 0 && <p className="dashboard-message warning">Decision history could not be loaded for {dashboardHistoryFailures} application(s). Decision totals may be incomplete. Refresh the page or check backend access.</p>}

                  <div className="metrics-grid">

                    <button type="button" className="metric-action" onClick={() => setDashboardStatusFilter('ALL')} aria-label="Show all applications">
                    <Metric
                        title="Total applications"
                        value={loanApplications.length.toLocaleString('en-IN')}
                        change="Backend data"
                        subtitle="from backend"
                        icon={FileText}
                        accent="blue"
                    />
                    </button>

                    <button type="button" className="metric-action" onClick={() => setDashboardStatusFilter('APPROVED')} aria-label="Filter approved applications">
                    <Metric
                        title="Approval rate"
                        value={`${approvalRate}%`}
                        change="Backend data"
                        subtitle={`${totalDecisions} total applications`}
                        icon={CircleCheck}
                        accent="green"
                    />
                    </button>

                    <div className="metric-action static">
                    <Metric
                        title="Avg. credit score"
                        value={averageScore ?? 'N/A'}
                        change="Backend data"
                        subtitle="from evaluated applications"
                        icon={Gauge}
                        accent="purple"
                    />
                    </div>

                    <div className="metric-action static">
                    <Metric
                        title="Portfolio value"
                        value={portfolioValue.toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })}
                        change="Backend data"
                        subtitle="total applied amount"
                        icon={Wallet}
                        accent="amber"
                    />
                    </div>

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

                        <span className="select-button static" aria-label="Chart period: last 12 months">
                          Last 12 months
                        </span>

                      </div>

                      <div className="chart-summary">
                        <strong>{applicationsLast12Months.toLocaleString('en-IN')}</strong>

                        <span className="trend-pill">
                      <Activity size={14} />
                      Updated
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
                          <p>Current application status across the portfolio</p>
                        </div>

                        <span className="more-button static" title="Decision actions are not configured">
                          <MoreHorizontal size={19} />
                        </span>

                      </div>

                      <div className="donut-wrap">
                        <div className="donut" style={decisionDonutStyle}>
                          <div className="donut-inner">
                            <strong>{totalDecisions}</strong>
                            <span>Total</span>
                          </div>
                        </div>
                      </div>

                      <div className="legend">
                        {decisionLegend.map(item => (
                          <Legend
                              key={item.key}
                              color={item.color}
                              label={item.label}
                              value={`${totalDecisions ? (decisionCounts[item.key] / totalDecisions * 100).toFixed(1) : '0.0'}% (${decisionCounts[item.key]})`}
                          />
                        ))}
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

                      <label className="dashboard-filter-label">
                        <SlidersHorizontal size={14} />
                        <select value={dashboardStatusFilter} onChange={e => setDashboardStatusFilter(e.target.value)} aria-label="Filter application table by status">
                          <option value="ALL">All statuses</option>
                          <option value="PENDING">Pending</option>
                          <option value="APPROVED">Approved</option>
                          <option value="REJECTED">Rejected</option>
                          <option value="MANUAL_REVIEW">Manual review</option>
                          <option value="UNDER_REVIEW">Under review</option>
                          <option value="CANCELLED">Cancelled</option>
                        </select>
                      </label>
                      <label className="dashboard-filter-label period-filter">
                        <select value={dashboardPeriod} onChange={e => setDashboardPeriod(e.target.value)} aria-label="Filter application table by creation date">
                          <option value="30D">Last 30 days</option>
                          <option value="90D">Last 90 days</option>
                          <option value="12M">Last 12 months</option>
                          <option value="ALL">All time</option>
                        </select>
                      </label>

                    </div>

                    <ApplicationTable rows={filtered} onView={row => { setSelectedLoanDetailsId(row.applicationId); setActive('Loan Application Details'); }} />

                  </section>

                </>

            ) : active === 'Loan Application Details' ? (
                (() => {
                  const application = loanApplications.find(item => String(item.id) === String(selectedLoanDetailsId));
                  const customer = application ? customers.find(item => String(item.id) === String(application.customerId)) : null;
                  const customerName = customer
                    ? `${customer.firstName || ''} ${customer.lastName || ''}`.trim()
                    : application ? `Customer #${application.customerId}` : 'Unknown customer';
                  const status = String(application?.status || 'UNKNOWN').replaceAll('_', ' ');
                  return (
                    <section className="loan-application-detail-page">
                      <div className="loan-detail-toolbar">
                        <button type="button" className="secondary-button" onClick={() => setActive('Loan Applications')}>
                          ← Back to applications
                        </button>
                        <span className="loan-detail-context">LOAN APPLICATION DETAILS</span>
                      </div>
                      {!application ? (
                        <div className="panel loan-detail-empty">
                          <h3>Application not found</h3>
                          <p>The selected application is not available in the currently loaded records.</p>
                          <button type="button" className="primary-button" onClick={() => setActive('Loan Applications')}>View all applications</button>
                        </div>
                      ) : (
                        <>
                          <section className="panel loan-detail-hero">
                            <div>
                              <span className="loan-detail-eyebrow">APPLICATION LN-{String(application.id).padStart(4, '0')}</span>
                              <h2>{application.loanPurpose || 'Loan application'}</h2>
                              <p>Submitted by {customerName} · Customer ID: {application.customerId}</p>
                            </div>
                            <Status status={status.charAt(0) + status.slice(1).toLowerCase()} />
                          </section>
                          <section className="panel loan-detail-section">
                            <div className="panel-header">
                              <div><h3>Application overview</h3><p>Complete information for this loan application</p></div>
                            </div>
                            <div className="loan-detail-grid">
                              <div><span>Application ID</span><strong>LN-{String(application.id).padStart(4, '0')}</strong></div>
                              <div><span>Customer name</span><strong>{customerName}</strong></div>
                              <div><span>Customer ID</span><strong>{application.customerId}</strong></div>
                              <div><span>Loan purpose</span><strong>{application.loanPurpose || 'Not provided'}</strong></div>
                              <div><span>Requested amount</span><strong>{Number(application.loanAmount || 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 })}</strong></div>
                              <div><span>Interest rate</span><strong>{application.interestRate != null ? `${application.interestRate}% per year` : 'Not available'}</strong></div>
                              <div><span>Repayment tenure</span><strong>{application.tenureMonths != null ? `${application.tenureMonths} months` : 'Not available'}</strong></div>
                              <div><span>Submitted date</span><strong>{application.createdAt ? new Date(application.createdAt).toLocaleString('en-IN') : 'Not available'}</strong></div>
                              <div><span>Current status</span><strong>{status}</strong></div>
                            </div>
                          </section>
                          <section className="loan-detail-actions">
                            {['PENDING', 'UNDER_REVIEW'].includes(String(application.status || '').toUpperCase()) && (
                              <button type="button" className="primary-button" onClick={() => openHumanReview(application)}>
                                {String(application.status).toUpperCase() === 'PENDING' ? 'Start review' : 'Continue review'}
                              </button>
                            )}
                            <button type="button" className="secondary-button" onClick={() => showReviewAudit(application)}>View audit history</button>
                            <button type="button" className="secondary-button" onClick={() => setActive('Loan Applications')}>Back to all applications</button>
                          </section>
                        </>
                      )}
                    </section>
                  );
                })()
            ) : active === 'Loan Applications' ? (
                <section className="panel applications-panel">
                  <div className="panel-header">
                    <div>
                      <h3>Loan Applications</h3>
                      <p>Loan application data from your backend</p>
                    </div>
                    <span className="status approved">{loanApplications.length} applications</span>
                  </div>

                  {reviewNotice && <p className="dialog-feedback success" role="status" style={{ margin: '16px 20px 0' }}>{reviewNotice}</p>}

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
                            <input required type="number" min="0" max="100" step="0.01" value={applicationForm.interestRate} onChange={e => setApplicationForm(prev => ({ ...prev, interestRate: e.target.value }))} style={{ padding: '11px', borderRadius: '8px', border: '1px solid #dbe2ee' }} />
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
                            <th>Human review</th>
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
                              <Fragment key={application.id}>
                                <tr>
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
                                  <td style={{ minWidth: '190px' }}>
                                    <button type="button" className="secondary-button" onClick={() => setSelectedLoanDetailsId(current => String(current) === String(application.id) ? null : application.id)} aria-expanded={String(selectedLoanDetailsId) === String(application.id)}>
                                      {String(selectedLoanDetailsId) === String(application.id) ? 'Hide details' : 'View details'}
                                    </button>
                                    {['PENDING', 'UNDER_REVIEW'].includes(String(application.status || '').toUpperCase()) && (
                                        <button type="button" className="secondary-button" onClick={() => openHumanReview(application)}>
                                          {String(application.status).toUpperCase() === 'PENDING' ? 'Start review' : 'Decide'}
                                        </button>
                                    )}
                                    <button type="button" className="secondary-button" style={{ marginLeft: '6px' }} onClick={() => showReviewAudit(application)}>Audit</button>
                                  </td>
                                </tr>
                                {String(selectedLoanDetailsId) === String(application.id) && (
                                  <tr className="loan-application-expanded-row" id={`loan-application-details-${application.id}`} key={`details-${application.id}`}>
                                    <td colSpan={9}>
                                      <div className="loan-application-expanded-details">
                                        <div><span>Application ID</span><strong>LN-{String(application.id).padStart(4, '0')}</strong></div>
                                        <div><span>Customer</span><strong>{customerName}</strong></div>
                                        <div><span>Loan purpose</span><strong>{application.loanPurpose || 'Not provided'}</strong></div>
                                        <div><span>Requested amount</span><strong>{Number(application.loanAmount || 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 })}</strong></div>
                                        <div><span>Interest rate</span><strong>{application.interestRate != null ? `${application.interestRate}% per year` : 'Not available'}</strong></div>
                                        <div><span>Repayment tenure</span><strong>{application.tenureMonths != null ? `${application.tenureMonths} months` : 'Not available'}</strong></div>
                                        <div><span>Submitted date</span><strong>{application.createdAt ? new Date(application.createdAt).toLocaleString('en-IN') : 'Not available'}</strong></div>
                                        <button type="button" className="secondary-button" onClick={() => setSelectedLoanDetailsId(null)}>Close details</button>
                                      </div>
                                    </td>
                                  </tr>
                                )}
                              </Fragment>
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
                        <section className="score-detail-panel" aria-live="polite">
                          <div className="score-detail-heading">
                            <div><span className="dialog-eyebrow">CREDIT ASSESSMENT</span><h3>Credit scoring result</h3><p>Generated from the selected customer's latest credit profile.</p></div>
                            <span className="score-detail-badge">{scoreResult.creditRiskCategory || scoreResult.riskCategory || 'Scored'}</span>
                          </div>
                          <div className="score-detail-primary">
                            <div><span>Credit score</span><strong>{scoreResult.creditScore ?? scoreResult.score ?? 'N/A'}</strong><small>Illustrative demo score · 300–900</small></div>
                            <div className="score-detail-meter"><span style={{width: `${Math.max(0, Math.min(100, (Number(scoreResult.creditScore ?? scoreResult.score) - 300) / 6))}%`}} /></div>
                          </div>
                          <div className="score-detail-grid">
                            {Object.entries(scoreResult).filter(([key, value]) => !['creditScore','score'].includes(key) && value !== null && value !== undefined && typeof value !== 'object').map(([key, value]) => (
                              <div key={key}><span>{key.replace(/([A-Z])/g, ' $1').replace(/^./, c => c.toUpperCase())}</span><strong>{String(value).replaceAll('_', ' ')}</strong></div>
                            ))}
                          </div>
                          {Object.entries(scoreResult).filter(([, value]) => value && typeof value === 'object').map(([key, value]) => (
                            <div className="score-component-section" key={key}><h4>{key.replace(/([A-Z])/g, ' $1').replace(/^./, c => c.toUpperCase())}</h4><div className="score-component-grid">{(Array.isArray(value) ? value.map((v,i)=>[String(i+1),v]) : Object.entries(value)).map(([name, detail]) => <div key={name}><span>{String(name).replace(/([A-Z])/g, ' $1').replaceAll('_',' ')}</span><strong>{typeof detail === 'object' && detail !== null ? JSON.stringify(detail) : String(detail)}</strong></div>)}</div></div>
                          ))}
                          <p className="score-demo-note">This is an illustrative application score, not a score issued by a real credit bureau.</p>
                        </section>
                    )}
                  </div>
                </section>
            ) : active === 'Eligibility Decisions' ? (
                <section className="panel applications-panel">
                  <div className="panel-header">
                    <div>
                      <h3>Loan Eligibility Evaluation</h3>
                      <p>Evaluate a loan application using the backend eligibility rules</p>
                    </div>
                    <span className="status approved">{pendingEligibilityApplications.length} pending</span>
                  </div>

                  <div style={{ padding: '24px', display: 'grid', gap: '16px', maxWidth: '760px' }}>
                    {loansLoading ? (
                        <p>Loading applications...</p>
                    ) : loansError ? (
                        <p style={{ color: '#dc2626' }}>{loansError}</p>
                    ) : pendingEligibilityApplications.length === 0 ? (
                        <div style={{ padding: '16px', borderRadius: '10px', background: '#f8fafc', border: '1px solid #e2e8f0' }}>
                          <h4 style={{ marginTop: 0 }}>No applications available for evaluation</h4>
                          <p style={{ marginBottom: 0 }}>
                            Only applications with PENDING status can be evaluated automatically.
                            Approved, rejected, and applications under human review cannot be evaluated again.
                          </p>
                        </div>
                    ) : (
                        <>
                          <label style={{ display: 'grid', gap: '8px', fontWeight: 600 }}>
                            Select pending loan application
                            <select
                                value={eligibilityLoanId}
                                onChange={e => {
                                  setEligibilityLoanId(e.target.value);
                                  setEligibilityResult(null);
                                  setEligibilityError('');
                                }}
                                style={{ padding: '12px', borderRadius: '8px', border: '1px solid #dbe2ee' }}
                            >
                              <option value="">Select application</option>
                              {pendingEligibilityApplications.map(app => {
                                const customer = customers.find(c => String(c.id) === String(app.customerId));
                                const name = customer
                                    ? ([customer.firstName, customer.lastName].filter(Boolean).join(' ') || `Customer #${app.customerId}`)
                                    : `Customer #${app.customerId}`;
                                return (
                                    <option key={app.id} value={app.id}>
                                      Application #{app.id} — {name} — ₹{Number(app.loanAmount).toLocaleString('en-IN')}
                                    </option>
                                );
                              })}
                            </select>
                          </label>

                          <button
                              className="primary-button"
                              onClick={evaluateEligibility}
                              disabled={!eligibilityLoanId || eligibilityLoading || eligibilityHistoryLoading || !!eligibilityResult}
                          >
                            <ShieldCheck size={16} />
                            {eligibilityLoading
                                ? 'Evaluating...'
                                : eligibilityHistoryLoading
                                    ? 'Checking Existing Decision...'
                                    : eligibilityResult
                                        ? 'Already Evaluated'
                                        : 'Evaluate Eligibility'}
                          </button>

                          {eligibilityResult && (
                              <div style={{ border: '1px solid #dbeafe', background: '#eff6ff', color: '#1e40af', borderRadius: '8px', padding: '12px' }}>
                                ✓ Already evaluated — current decision status:{' '}
                                <strong>{String(eligibilityResult.decision || 'UNKNOWN').replaceAll('_', ' ')}</strong>.
                                This application cannot be evaluated again.
                              </div>
                          )}
                        </>
                    )}

                    {eligibilityError && (
                        <div style={{ color: '#dc2626', margin: 0, display: 'grid', gap: '10px' }}>
                          <p style={{ margin: 0 }}>{eligibilityError}</p>
                          {eligibilityError.toLowerCase().includes('no credit profile') && (
                              <button
                                  className="primary-button"
                                  onClick={() => {
                                    const selected = loanApplications.find(app => String(app.id) === String(eligibilityLoanId));
                                    if (selected?.customerId) setScoringCustomerId(String(selected.customerId));
                                    setActive('Credit Scoring');
                                  }}
                              >
                                Create Credit Profile in Credit Scoring
                              </button>
                          )}
                        </div>
                    )}

                    {eligibilityResult && (
                        <div style={{ border: '1px solid #e2e8f0', borderRadius: '12px', padding: '20px', display: 'grid', gap: '14px' }}>
                          <div className="decision-detail-heading"><div><span className="dialog-eyebrow">AUTOMATED UNDERWRITING</span><h3 style={{ margin: '5px 0' }}>Eligibility decision</h3><p>{(() => { const app = loanApplications.find(item => String(item.id) === String(eligibilityLoanId)); return app ? `Application #${app.id} · ${app.loanPurpose || 'Loan application'} · ${Number(app.loanAmount || 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })}` : `Application #${eligibilityLoanId}`; })()}</p></div><span className={`status ${(eligibilityResult.decision || '').toLowerCase().replaceAll('_', '-')}`}>{String(eligibilityResult.decision || 'UNKNOWN').replaceAll('_', ' ')}</span></div>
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
                    <div>
                      <h3>Eligibility Decision History</h3>
                      <p>Audit trail of previous automated eligibility evaluations</p>
                    </div>
                  </div>

                  <div style={{ padding: '24px', display: 'grid', gap: '18px' }}>
                    {loansLoading ? (
                        <p>Loading loan applications...</p>
                    ) : loansError ? (
                        <p style={{ color: '#dc2626' }}>{loansError}</p>
                    ) : loanApplications.length === 0 ? (
                        <p>No loan applications available.</p>
                    ) : (
                        <label style={{ display: 'grid', gap: '8px', fontWeight: 600, maxWidth: '720px' }}>
                          Select loan application
                          <select
                              value={historyLoanId}
                              onChange={e => setHistoryLoanId(e.target.value)}
                              style={{ padding: '12px', borderRadius: '8px', border: '1px solid #dbe2ee' }}
                          >
                            <option value="">Select application</option>
                            {loanApplications.map(app => {
                              const customer = customers.find(c => String(c.id) === String(app.customerId));
                              const name = customer
                                  ? ([customer.firstName, customer.lastName].filter(Boolean).join(' ') || `Customer #${app.customerId}`)
                                  : `Customer #${app.customerId}`;
                              return (
                                  <option key={app.id} value={app.id}>
                                    Application #{app.id} — {name} — ₹{Number(app.loanAmount).toLocaleString('en-IN')} — {String(app.status || 'UNKNOWN').replaceAll('_', ' ')}
                                  </option>
                              );
                            })}
                          </select>
                        </label>
                    )}

                    {historyLoading && <p>Loading decision history...</p>}
                    {historyError && <p style={{ color: '#dc2626' }}>{historyError}</p>}

                    {!historyLoading && !historyError && historyLoanId && decisionHistory.length === 0 && (() => {
                      const selectedApplication = loanApplications.find(app => String(app.id) === String(historyLoanId));
                      const currentStatus = String(selectedApplication?.status || 'UNKNOWN').toUpperCase();
                      let explanation;

                      if (currentStatus === 'UNDER_REVIEW') {
                        explanation = 'This application is currently under human review. Automated evaluation is blocked while human review is active. Check the Human Review Audit Trail from the Loan Applications page.';
                      } else if (currentStatus === 'APPROVED' || currentStatus === 'REJECTED') {
                        explanation = `This application has reached a final status (${currentStatus}). Automated eligibility evaluation cannot be performed again. If the decision was made by a Loan Officer, check the Human Review Audit Trail from the Loan Applications page.`;
                      } else if (currentStatus === 'PENDING') {
                        explanation = 'This application has not yet been evaluated. Go to Eligibility Decisions to run the automated eligibility evaluation.';
                      } else {
                        explanation = `Current application status: ${currentStatus}.`;
                      }

                      return (
                          <div style={{ padding: '16px', borderRadius: '10px', border: '1px solid #e2e8f0', background: '#f8fafc' }}>
                            <h4 style={{ marginTop: 0 }}>No automated decision history found</h4>
                            <p>This application has not generated an automated eligibility decision history record.</p>
                            <p style={{ marginBottom: 0 }}><strong>{explanation}</strong></p>
                          </div>
                      );
                    })()}

                    {decisionHistory.length > 0 && (
                      <div className="history-summary-strip">
                        <div><span>Recorded evaluations</span><strong>{decisionHistory.length}</strong></div>
                        <div><span>Latest evaluation</span><strong>{decisionHistory[0]?.evaluatedAt ? new Date(decisionHistory[0].evaluatedAt).toLocaleDateString('en-IN') : 'Date unavailable'}</strong></div>
                        <div><span>Latest outcome</span><strong>{String(decisionHistory[0]?.decision || 'UNKNOWN').replaceAll('_', ' ')}</strong></div>
                      </div>
                    )}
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
                      <p>Customer data from your backend</p>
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
                <div className="settings-page">
                  <section className="settings-intro panel">
                    <div className="settings-intro-icon"><Settings size={22} /></div>
                    <div><h2>Settings & profile</h2><p>Review your account identity, access level, and workspace information.</p></div>
                    <span className="settings-readonly">Read-only configuration</span>
                  </section>
                  <div className="settings-grid">
                    <section className="panel settings-card">
                      <div className="settings-card-heading"><div className="settings-icon blue"><Users size={18} /></div><div><h3>Account profile</h3><p>Signed-in identity and access</p></div></div>
                      <dl>
                        <div><dt>Display name</dt><dd>{getDisplayName(user, token)}</dd></div>
                        <div><dt>Email address</dt><dd>{user.email || '—'}</dd></div>
                        <div><dt>Workspace role</dt><dd><span className="role-chip">{user.role || 'Authenticated user'}</span></dd></div>
                        <div><dt>Authentication</dt><dd>JWT access token</dd></div><div><dt>Account type</dt><dd>{isCustomer ? "Customer portal" : "Staff workspace"}</dd></div>
                      </dl>
                      <button className="settings-action" onClick={logout}><LogOut size={15} /> Sign out securely</button>
                    </section>
                    <section className="panel settings-card">
                      <div className="settings-card-heading"><div className="settings-icon purple"><Activity size={18} /></div><div><h3>Workspace</h3><p>Current application environment</p></div></div>
                      <dl>
                        <div><dt>Platform</dt><dd>LoanEngine</dd></div>
                        <div><dt>Environment</dt><dd><span className="environment-chip"><i className="live-dot" /> Demo environment</span></dd></div>
                        <div><dt>Timezone</dt><dd>{Intl.DateTimeFormat().resolvedOptions().timeZone}</dd></div>
                        <div><dt>Date format</dt><dd>DD/MM/YYYY · en-IN</dd></div>
                      </dl>
                    </section>
                    <section className="panel settings-card">
                      <div className="settings-card-heading"><div className="settings-icon amber"><ShieldCheck size={18} /></div><div><h3>Decision policy</h3><p>Illustrative engine configuration</p></div></div>
                      <dl>
                        <div><dt>Scoring model</dt><dd>Credit Scoring Engine v1.0</dd></div>
                        <div><dt>Score range</dt><dd>300–900</dd></div>
                        <div><dt>Eligibility rules</dt><dd>Rule version supplied by evaluation</dd></div>
                        <div><dt>Policy controls</dt><dd>Managed by backend configuration</dd></div>
                      </dl>
                      <p className="settings-note">Thresholds and scoring weights are illustrative demo rules, not a real lending policy.</p>
                    </section>
                    <section className="panel settings-card">
                      <div className="settings-card-heading"><div className="settings-icon green"><LockKeyhole size={18} /></div><div><h3>Data & privacy</h3><p>Demo data and session handling</p></div></div>
                      <dl>
                        <div><dt>Data classification</dt><dd>Synthetic demo data</dd></div>
                        <div><dt>Credit bureau source</dt><dd>Not connected</dd></div>
                        <div><dt>Backend connectivity</dt><dd><span className="environment-chip"><i className="live-dot" /> API-backed workspace</span></dd></div>
                        <div><dt>Session</dt><dd>JWT access token stored in browser</dd></div>
                      </dl>
                      <p className="settings-note">Illustrative demo data only. Not real credit bureau information. Do not enter real customer financial information.</p>
                    </section>
                  </div>
                  <div className="settings-footer"><span>Some settings are read-only because the backend does not currently expose workspace configuration APIs.</span><button className="secondary-button" onClick={() => setActive('Overview')}>Back to overview</button></div>
                </div>
            ) : (
                <section className="panel placeholder-panel">
                  <div className="placeholder-icon"><Sparkles size={23} /></div>
                  <h2>{active}</h2>
                  <p>This workspace is designed. Next, we'll connect it to your existing Spring Boot APIs and make each action functional.</p>
                  <div className="placeholder-actions">
                    <button className="primary-button" onClick={() => setActive(isCustomer ? 'Customer Portal' : 'Overview')}>Back to overview</button>
                    <span className="secondary-button static">API integration planned</span>
                  </div>
                </section>
            )}

            {reviewDialog && (
                <div className="dialog-backdrop" role="presentation" onMouseDown={event => { if (event.target === event.currentTarget && !reviewSubmitting) setReviewDialog(null); }}>
                  <section className="workflow-dialog" role="dialog" aria-modal="true" aria-labelledby="review-dialog-title">
                    <div className="workflow-dialog-header">
                      <div>
                        <span className="dialog-eyebrow">LOAN OFFICER WORKFLOW</span>
                        <h2 id="review-dialog-title">Review application #{reviewDialog.id}</h2>
                        <p>Record a decision with a clear explanation for the audit trail.</p>
                      </div>
                      <button type="button" className="dialog-close" onClick={() => setReviewDialog(null)} disabled={reviewSubmitting} aria-label="Close review dialog"><X size={18} /></button>
                    </div>
                    <div className="review-progress" aria-label="Review workflow progress">
                      <span className="complete">Application received</span><i /><span className={String(reviewDialog.status).toUpperCase() === 'UNDER_REVIEW' ? 'current' : ''}>Officer review</span><i /><span>Final decision</span>
                    </div>
                    <div className="dialog-context-grid">
                      <div><span>Application amount</span><strong>{Number(reviewDialog.loanAmount || 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })}</strong></div>
                      <div><span>Current status</span><strong>{String(reviewDialog.status || 'UNKNOWN').replaceAll('_', ' ')}</strong></div>
                      <div><span>Customer ID</span><strong>#{reviewDialog.customerId ?? 'N/A'}</strong></div>
                      <div><span>Loan purpose</span><strong>{reviewDialog.loanPurpose || 'Not provided'}</strong></div>
                    </div>
                    <label className="dialog-field">Review action
                      <select value={reviewAction} onChange={event => setReviewAction(event.target.value)} disabled={String(reviewDialog.status).toUpperCase() !== 'UNDER_REVIEW'}>
                        {String(reviewDialog.status).toUpperCase() === 'PENDING' ? <option value="START_REVIEW">Start review</option> : <><option value="APPROVE">Approve application</option><option value="REJECT">Reject application</option></>}
                      </select>
                    </label>
                    <label className="dialog-field">Review notes <span>Required · 10–2,000 characters</span>
                      <textarea value={reviewNotes} onChange={event => setReviewNotes(event.target.value)} maxLength={2000} rows={5} placeholder="Summarize the checks performed and the reason for this action…" />
                      <small className="dialog-character-count">{reviewNotes.trim().length}/2,000 characters</small>
                    </label>
                    {reviewDialogError && <p className="dialog-feedback error" role="alert">{reviewDialogError}</p>}
                    <div className="workflow-dialog-actions">
                      <button type="button" className="secondary-button" onClick={() => setReviewDialog(null)} disabled={reviewSubmitting}>Cancel</button>
                      <button type="button" className="primary-button" onClick={submitHumanReview} disabled={reviewSubmitting || reviewNotes.trim().length < 10}>
                        {reviewSubmitting ? 'Saving review…' : 'Save review action'}
                      </button>
                    </div>
                  </section>
                </div>
            )}

            {auditDialog && (
                <div className="dialog-backdrop" role="presentation" onMouseDown={event => { if (event.target === event.currentTarget) setAuditDialog(null); }}>
                  <section className="workflow-dialog audit-dialog" role="dialog" aria-modal="true" aria-labelledby="audit-dialog-title">
                    <div className="workflow-dialog-header">
                      <div>
                        <span className="dialog-eyebrow">APPLICATION AUDIT</span>
                        <h2 id="audit-dialog-title">Review history · #{auditDialog.application.id}</h2>
                        <p>Human review actions recorded for this application.</p>
                      </div>
                      <button type="button" className="dialog-close" onClick={() => setAuditDialog(null)} aria-label="Close audit dialog"><X size={18} /></button>
                    </div>
                    {auditLoading ? <p className="dialog-empty">Loading audit records…</p> : auditError ? <p className="dialog-feedback error" role="alert">{auditError}</p> : auditDialog.records.length === 0 ? <p className="dialog-empty">No human review audit records are available for this application.</p> : (
                      <div className="audit-record-list">
                        {auditDialog.records.map((record, index) => (
                          <article className="audit-record" key={record.id ?? `${record.createdAt}-${index}`}>
                            <div className="audit-record-top"><strong>{String(record.action || 'REVIEW').replaceAll('_', ' ')}</strong><time>{record.createdAt ? new Date(record.createdAt).toLocaleString('en-IN') : 'Timestamp unavailable'}</time></div>
                            <p>{record.previousStatus || '—'} <ArrowUpRight size={13} /> {record.newStatus || '—'}</p>
                            <div><span>Reviewer</span><b>{record.reviewerEmail || 'Not available'}</b></div>
                            <blockquote>{record.notes || 'No notes recorded.'}</blockquote>
                          </article>
                        ))}
                      </div>
                    )}
                    <div className="workflow-dialog-actions"><button type="button" className="secondary-button" onClick={() => setAuditDialog(null)}>Close</button></div>
                  </section>
                </div>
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
  const [registrationRole, setRegistrationRole] = useState('CUSTOMER');
  const [officerRegistrationCode, setOfficerRegistrationCode] = useState('');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [dateOfBirth, setDateOfBirth] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');

  async function submit(e) {
    e.preventDefault();

    setBusy(true);
    setError('');
    setNotice('');

    try {

      if (mode === 'register') {

        if (password !== confirmPassword) throw new Error('Passwords do not match.');
        await authApi.register({ firstName, lastName, email, phoneNumber, dateOfBirth, password, role: registrationRole, ...(registrationRole === 'LOAN_OFFICER' ? { officerRegistrationCode } : {}) });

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

            {mode === 'register' && (
                <>
                  <label>First name</label>
                  <input value={firstName} onChange={e => setFirstName(e.target.value)} autoComplete="given-name" maxLength={100} placeholder="First name" required />
                  <label>Last name</label>
                  <input value={lastName} onChange={e => setLastName(e.target.value)} autoComplete="family-name" maxLength={100} placeholder="Last name" required />
                  <label>Mobile number</label>
                  <input type="tel" value={phoneNumber} onChange={e => setPhoneNumber(e.target.value)} autoComplete="tel" pattern="[+]?[0-9]{10,15}" placeholder="10–15 digits" required />
                  <label>Date of birth</label>
                  <input type="date" value={dateOfBirth} onChange={e => setDateOfBirth(e.target.value)} max={getYesterdayDateInputValue()} required />
                  <label>Account type</label>
                  <select
                      value={registrationRole}
                      onChange={e => { setRegistrationRole(e.target.value); setOfficerRegistrationCode(''); }}
                      required
                  >
                    <option value="CUSTOMER">Customer</option>
                    <option value="LOAN_OFFICER">Loan Officer</option>
                  </select>
                  {registrationRole === 'LOAN_OFFICER' && (
                      <>
                        <label>Loan Officer invitation code</label>
                        <input
                            type="password"
                            value={officerRegistrationCode}
                            onChange={e => setOfficerRegistrationCode(e.target.value)}
                            placeholder="Enter invitation code"
                            required
                        />
                      </>
                  )}
                </>
            )}

            <label>Email address</label>

            <input
                type="email"
                autoComplete="email"
                maxLength={254}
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
                maxLength={72}
                required
            />

            {mode === 'register' && (<>
              <label>Confirm password</label>
              <input type="password" autoComplete="new-password" value={confirmPassword} onChange={e => setConfirmPassword(e.target.value)} placeholder="Re-enter password" minLength={8} maxLength={72} required />
            </>)}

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
                type="submit"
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
                      type="button"
                      onClick={() => {
                        setMode('register');
                        setRegistrationRole('CUSTOMER');
                        setOfficerRegistrationCode('');
                        setFirstName(''); setLastName(''); setPhoneNumber(''); setDateOfBirth(''); setConfirmPassword('');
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
                      type="button"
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

        <span className="change neutral">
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

function ApplicationTable({ rows, onView }) {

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
                  <button type="button" className="dashboard-row-view-button" onClick={() => onView?.(r)} aria-label={`View application ${r.id}`}>
                    View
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
  const normalizedStatus = String(status || '').trim().toLowerCase();
  const cls = ['manual review', 'under review'].includes(normalizedStatus)
      ? 'review'
      : normalizedStatus === 'cancelled'
          ? 'pending'
          : normalizedStatus.replaceAll(' ', '-');

  return (

      <span className={`status ${cls}`}>

      <i />

        {status}

    </span>
  );
}

createRoot(document.getElementById('root')).render(<App />);
