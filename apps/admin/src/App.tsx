import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AdminLayout } from './layouts/AdminLayout';
import { ChannelsPage } from './pages/ChannelsPage';
import { DashboardPage } from './pages/DashboardPage';
import { EntitlementsPage } from './pages/EntitlementsPage';
import { OrdersPage } from './pages/OrdersPage';
import { PlansPage } from './pages/PlansPage';
import { RefundsPage } from './pages/RefundsPage';
import { SubscriptionsPage } from './pages/SubscriptionsPage';
import { WebhooksPage } from './pages/WebhooksPage';

export const App: React.FC = () => {
  return (
    <BrowserRouter>
      <AdminLayout>
        <Routes>
          <Route path="/" element={<DashboardPage />} />
          <Route path="/plans" element={<PlansPage />} />
          <Route path="/orders" element={<OrdersPage />} />
          <Route path="/subscriptions" element={<SubscriptionsPage />} />
          <Route path="/entitlements" element={<EntitlementsPage />} />
          <Route path="/refunds" element={<RefundsPage />} />
          <Route path="/channels" element={<ChannelsPage />} />
          <Route path="/webhooks" element={<WebhooksPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AdminLayout>
    </BrowserRouter>
  );
};

export default App;
