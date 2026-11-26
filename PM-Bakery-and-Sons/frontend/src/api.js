const BASE = import.meta.env.VITE_API_URL || '';

export async function api(path, opts = {}) {
  const token = localStorage.getItem('pm_token');
  let res;
  try {
    res = await fetch(BASE + '/api' + path, {
      ...opts,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? {
          Authorization: 'Bearer ' + token
        } : {}),
        ...opts.headers
      },
      body: opts.body && typeof opts.body !== 'string' ? JSON.stringify(opts.body) : opts.body
    });
  } catch {
    throw new Error('Cannot connect to Spring Boot API. Is the backend running on port 8080?');
  }
  const text = await res.text();
  let data;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = {
      message: text
    };
  }
  ;
  if (!res.ok) throw new Error(data?.message || data?.detail || 'Request failed: HTTP ' + res.status);
  return data;
}

export const storeAuth = d => {
  localStorage.setItem('pm_token', d.token);
  localStorage.setItem('pm_user', JSON.stringify({
    name: d.name,
    email: d.email,
    role: d.role,
    phone: d.phone,
    phoneVerified: d.phoneVerified,
    authProvider: d.authProvider
  }));
};

export const currentUser = () => {
  try {
    return JSON.parse(localStorage.getItem('pm_user') || 'null');
  } catch {
    return null;
  }
};

export const logout = () => {
  localStorage.removeItem('pm_token');
  localStorage.removeItem('pm_user');
};
