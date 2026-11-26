import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import { Routes, Route, Navigate } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import { ShoppingBag, Menu, X, Leaf, Crown, Truck, CakeSlice, Utensils, Clock, ArrowRight, ChevronRight, Minus, Plus, Trash2, Phone, MapPin, Mail, Instagram, Search, Heart, CheckCircle2, Package, ShieldCheck, LogIn, LogOut, Settings, CalendarDays, MessageCircle, UserRound, ClipboardList, PlusCircle } from 'lucide-react';
import { api, storeAuth, currentUser, logout } from './api';
import './style.css';

const Context = createContext(null);
const useShop = () => useContext(Context);
const cash = n => '₹' + Number(n || 0).toLocaleString('en-IN');
const cakeImg = 'https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=1300&auto=format&fit=crop&q=85';
const foodImg = 'https://images.unsplash.com/photo-1563245372-f21724e3856d?w=750&auto=format&fit=crop&q=80';
const noodleImg = 'https://images.unsplash.com/photo-1569718212165-3a8278d5f624?w=750&auto=format&fit=crop&q=80';
const defaultCustom = {
  cream: 'Vanilla',
  sponge: 'Chocolate',
  filling: 'Chocolate Ganache',
  weight: '1 kg',
  shape: 'Round',
  cakeMessage: 'Happy Birthday',
  designNotes: ''
};

function ShopProvider({
  children
}) {
  const [products, setProducts] = useState([]),
    [cart, setCart] = useState(() => {
      try {
        return JSON.parse(localStorage.getItem('pm_cart') || '[]');
      } catch {
        return [];
      }
    }),
    [user, setUser] = useState(currentUser),
    [notice, setNotice] = useState(''),
    [loading, setLoading] = useState(true);
  useEffect(() => {
    api('/products').then(setProducts).catch(e => setNotice(e.message)).finally(() => setLoading(false));
  }, []);
  useEffect(() => {
    localStorage.setItem('pm_cart', JSON.stringify(cart));
  }, [cart]);
  useEffect(() => {
    if (!notice) return;
    const t = setTimeout(() => setNotice(''), 5200);
    return () => clearTimeout(t);
  }, [notice]);
  const add = (product, options = null) => {
    const key = options ? product.id + '-' + JSON.stringify(options) : String(product.id);
    setCart(old => {
      const found = old.find(x => x.key === key);
      if (found) return old.map(x => x.key === key ? {
        ...x,
        quantity: x.quantity + 1
      } : x);
      return [...old, {
        key,
        productId: product.id,
        name: product.name,
        price: product.price,
        imageUrl: product.imageUrl,
        quantity: 1,
        options
      }];
    });
    setNotice(product.name + ' added to your bag');
  };
  const qty = (key, diff) => setCart(old => old.map(x => x.key === key ? {
    ...x,
    quantity: x.quantity + diff
  } : x).filter(x => x.quantity > 0));
  const value = {
    products,
    setProducts,
    cart,
    setCart,
    add,
    qty,
    user,
    setUser,
    notice,
    setNotice,
    loading
  };
  return <Context.Provider value={value}>
    {children}
  </Context.Provider>;
}

function Logo({
  small = false
}) {
  return <Link className={'brand ' + (small ? 'brand-small' : '')} to="/">
    <img src="/pm-logo.png" alt="PM Bakery & Sons logo" />
    <span>
      <strong>PM Bakery & Sons</strong>
      <small>100% EGGLESS · BAKED WITH LOVE</small>
    </span>
  </Link>;
}

function Header() {
  const {
      cart,
      user
    } = useShop(),
    [open, setOpen] = useState(false),
    loc = useLocation();
  useEffect(() => setOpen(false), [loc]);
  const links = [['/', 'Home'], ['/cakes', 'Cakes'], ['/customize', 'Customize Cake'], ['/fast-food', 'Fast Food'], ['/membership', 'Subscription'], ['/about', 'About Us'], ['/contact', 'Contact']];
  return <>
    <div className="top-strip">✦ 100% EGGLESS · EVERY CAKE TELLS A STORY · MADE WITH LOVE ✦</div>
    <header className="header">
      <div className="navwrap">
        <Logo />
        <nav className={open ? 'navlinks show' : 'navlinks'}>
          {links.map(([to, label]) => <NavLink key={to} end={to === '/'} to={to}>
            {label}
          </NavLink>)}
        </nav>
        <div className="actions">
          <Link title="Your account" to="/account">
            <UserRound size={20} />
          </Link>
          <Link title="Your shopping bag" to="/cart" className="bag-icon">
            <ShoppingBag size={21} />
            <span>
              {cart.reduce((s, x) => s + x.quantity, 0)}
            </span>
          </Link>
          <button className="icon-btn mobile-menu" onClick={() => setOpen(!open)} aria-label="Toggle menu">
            {open ? <X /> : <Menu />}
          </button>
        </div>
      </div>
    </header>
  </>;
}

function Footer() {
  return <footer className="footer">
    <div className="container footer-grid">
      <div>
        <Logo small />
        <p>Sweet moments, made unforgettable. Bespoke eggless cakes and flavourful vegetarian favourites for every celebration.</p>
      </div>
      <div>
        <h4>Explore</h4>
        <Link to="/cakes">Our Cakes</Link>
        <Link to="/customize">Design Your Cake</Link>
        <Link to="/fast-food">Fast Food</Link>
        <Link to="/membership">PM Bakery Club</Link>
      </div>
      <div>
        <h4>Customer Care</h4>
        <Link to="/tracking">Track Your Order</Link>
        <Link to="/account">My Account</Link>
        <Link to="/contact">Contact Us</Link>
        <Link to="/admin">Owner Dashboard</Link>
      </div>
      <div>
        <h4>Made With Love</h4>
        <p>100% Eggless<br />Fresh on order<br />Pickup & delivery scheduling</p>
        <p className="tiny">Contact details and opening hours to be configured by the shop owner.</p>
      </div>
    </div>
    <div className="footer-bottom">© {new Date().getFullYear()} PM Bakery & Sons. All rights reserved. · Premium bakery experience</div>
  </footer>;
}

function Page({
  children
}) {
  const l = useLocation();
  return <motion.div
           key={l.pathname}
           initial={{
    opacity: 0,
    y: 12
  }}
           animate={{
    opacity: 1,
    y: 0
  }}
           exit={{
    opacity: 0,
    y: -8
  }}
           transition={{
    duration: .32
  }}
         >
    {children}
  </motion.div>;
}

function Head({
  eyebrow,
  title,
  sub
}) {
  return <section className="page-heading">
    <div className="container">
      <p className="eyebrow">
        {eyebrow}
      </p>
      <h1>
        {title}
      </h1>
      <p>
        {sub}
      </p>
    </div>
  </section>;
}

function ProductCard({
  p
}) {
  const {
    add
  } = useShop();
  const nav = useNavigate();
  return <motion.article
           className="product-card"
           whileHover={{
    y: -5
  }}
           transition={{
    duration: .22
  }}
         >
    <div className="product-photo">
      <img src={p.imageUrl || cakeImg} alt={p.name} loading="lazy" />
      <span className="eggless">🌿 Eggless</span>
      {p.featured && <span className="bestseller">Popular</span>}
    </div>
    <div className="product-body">
      <span className="category-label">
        {p.category === 'CAKE' ? 'SIGNATURE CAKE' : 'FAST FOOD'}
      </span>
      <h3>
        {p.name}
      </h3>
      <p>
        {p.description}
      </p>
      <div className="product-bottom">
        <strong>
          {cash(p.price)}
          {p.category === 'CAKE' ? <small> / ½ kg</small> : null}
        </strong>
        <button className="add-button" onClick={() => p.customizable ? nav('/customize') : add(p)}>
          {p.customizable ? 'Customize' : '+ Add'}
        </button>
      </div>
    </div>
  </motion.article>;
}

function Home() {
  const {
    products
  } = useShop();
  const categories = [{
    name: 'Birthday Cakes',
    desc: 'Beautiful moments deserve beautiful cakes.',
    to: '/cakes',
    img: 'https://images.unsplash.com/photo-1586788680434-30d324b2d46f?w=600'
  }, {
    name: 'Create Your Cake',
    desc: 'Your cream, your sponge, your story.',
    to: '/customize',
    img: cakeImg
  }, {
    name: 'Steamed & Fried Momos',
    desc: 'Hot, fresh and flavourful.',
    to: '/fast-food',
    img: foodImg
  }, {
    name: 'Street-Style Chowmein',
    desc: 'The perfect savoury indulgence.',
    to: '/fast-food',
    img: noodleImg
  }];
  return <>
    <section className="hero">
      <div className="hero-copy">
        <div className="eyebrow cream">THE ART OF SWEET CELEBRATIONS</div>
        <h1>Celebrate life's <em>sweetest</em> <span>moments.</span></h1>
        <p>Premium eggless cakes for birthdays, celebrations and everything worth remembering.</p>
        <div className="hero-tags">
          <span><Leaf />100% Eggless</span>
          <span><CakeSlice />Custom Cakes</span>
          <span><Utensils />Fast Food</span>
        </div>
        <div className="hero-actions">
          <Link className="gold-button" to="/cakes">Order Now <ArrowRight size={17} /></Link>
          <Link className="outline-button" to="/customize">Customize Your Cake</Link>
        </div>
      </div>
      <div className="hero-photo">
        <img src={cakeImg} alt="Luxurious celebration cake" />
        <div className="quality-seal">✦<strong>100%</strong><span>EGGLESS</span></div>
      </div>
    </section>
    <Link className="membership-ribbon" to="/membership">
      <Crown />
      <div>
        <strong>Monthly Subscription</strong>
        <small>Become a PM Bakery member & enjoy more</small>
      </div>
      <span className="ribbon-divider" />
      <b>15% OFF</b>
      <span className="ribbon-divider" />
      <p>Only <strong>₹299</strong> / Month</p>
      <span className="ribbon-button">Subscribe Now <ArrowRight size={15} /></span>
    </Link>
    <section className="section container">
      <SectionTitle
        eyebrow="THE PM EXPERIENCE"
        title="Explore Our Offerings"
        sub="A world of delicious indulgence, crafted with care."
      />
      <div className="category-grid">
        {categories.map(c => <Link to={c.to} className="category-card" key={c.name}>
          <img src={c.img} alt={c.name} />
          <div>
            <h3>
              {c.name}
            </h3>
            <span>
              {c.desc}
            </span>
            <span className="round-arrow">
              <ArrowRight size={16} />
            </span>
          </div>
        </Link>)}
      </div>
    </section>
    <div className="feature-strip">
      <div><Truck /> Scheduled Pickup & Delivery</div>
      <div><MessageCircle /> WhatsApp Order Updates</div>
      <div><Crown /> 15% Member Discount</div>
      <div><CakeSlice /> Fully Customizable Cakes</div>
      <div><Leaf /> 100% Eggless</div>
    </div>
    <section className="section container">
      <SectionTitle
        eyebrow="OUR BESTSELLERS"
        title="A Little Something Special"
        sub="Handpicked favourites for your happiest days."
      />
      <div className="product-grid">
        {products.filter(p => p.featured && !p.customizable).slice(0, 4).map(p => <ProductCard key={p.id} p={p} />)}
      </div>
      <div className="centered">
        <Link className="dark-button" to="/cakes">Explore Collection <ArrowRight size={17} /></Link>
      </div>
    </section>
    <section className="story-cta">
      <span className="eyebrow cream">MADE ONLY FOR YOU</span>
      <h2>Every cake begins with a dream.</h2>
      <p>Mix a vanilla frosting with rich chocolate sponge, choose the filling, and create the perfect celebration.</p>
      <Link className="gold-button" to="/customize">Create Your Cake <ArrowRight size={17} /></Link>
    </section>
  </>;
}

function SectionTitle({
  eyebrow,
  title,
  sub
}) {
  return <div className="section-title">
    <span className="eyebrow">
      {eyebrow}
    </span>
    <h2>
      {title}
    </h2>
    <div className="ornament">❦</div>
    {sub && <p>
      {sub}
    </p>}
  </div>;
}

function Catalog({
  kind
}) {
  const {
    products,
    loading
  } = useShop();
  const [filter, setFilter] = useState('All');
  const types = kind === 'CAKE' ? ['All', 'Chocolate', 'Vanilla', 'Red Velvet', 'Butterscotch', 'Pineapple', 'Black Forest'] : ['All', 'Momos', 'Chowmein'];
  const arr = products.filter(p => p.category === kind && (filter === 'All' || p.name.toLowerCase().includes(filter.toLowerCase())));
  return <>
    <Head
      eyebrow={kind === 'CAKE' ? 'THE SIGNATURE COLLECTION' : 'A LITTLE SAVOURY INDULGENCE'}
      title={kind === 'CAKE' ? 'Our Cake Collection' : 'Fast Food Corner'}
      sub={kind === 'CAKE' ? 'A flavour for every celebration, always eggless.' : 'Momos and chowmein, fresh, hot and made to delight.'}
    />
    <section className="section container">
      <div className="filters">
        {types.map(f => <button className={filter === f ? 'selected' : ''} key={f} onClick={() => setFilter(f)}>
          {f}
        </button>)}
      </div>
      {loading ? <p>Loading menu...</p> : <div className="product-grid">
        {arr.map(p => <ProductCard key={p.id} p={p} />)}
      </div>}
      {!arr.length && !loading && <div className="empty-state">No products in this category yet.</div>}
      {kind === 'CAKE' && <div className="callout">
        <div>
          <span className="eyebrow">CUSTOM BIRTHDAY CAKES</span>
          <h2>Have something different in mind?</h2>
          <p>Choose your frosting flavour, chocolate or vanilla sponge, filling and message.</p>
        </div>
        <Link className="gold-button" to="/customize">Design a Cake <ArrowRight size={17} /></Link>
      </div>}
    </section>
  </>;
}

function Customize() {
  const {
      products,
      add,
      setNotice
    } = useShop(),
    [form, setForm] = useState(defaultCustom),
    [uploading, setUploading] = useState(false);
  const customProduct = products.find(p => p.customizable);
  const update = (k, v) => setForm(s => ({
    ...s,
    [k]: v
  }));
  const upload = async file => {
    if (!file) return;
    setUploading(true);
    try {
      const fd = new FormData();
      fd.append('file', file);
      const res = await fetch((import.meta.env.VITE_API_URL || '') + '/api/uploads/cake-reference', {
        method: 'POST',
        body: fd
      });
      const json = await res.json();
      if (!res.ok) throw new Error(json.message || 'Upload failed');
      update('referenceImageUrl', json.url);
      setNotice('Cake reference photo uploaded');
    } catch (e) {
      setNotice(e.message);
    } finally {
      setUploading(false);
    }
  };
  const choices = {
    cream: ['Vanilla', 'Chocolate', 'Butterscotch', 'Strawberry', 'Pineapple', 'Red Velvet', 'Black Forest'],
    sponge: ['Chocolate', 'Vanilla', 'Red Velvet', 'Butterscotch', 'Pineapple', 'Marble Chocolate & Vanilla', 'Alternating Chocolate & Vanilla'],
    filling: ['Vanilla Cream', 'Chocolate Ganache', 'Chocolate Cream', 'Butterscotch Cream', 'Strawberry Cream', 'Fruit Filling'],
    weight: ['0.5 kg', '1 kg', '1.5 kg', '2 kg', '3 kg'],
    shape: ['Round', 'Heart', 'Square', 'Custom Shape']
  };
  const weightMultiplier = {
    '0.5 kg': 1,
    '1 kg': 2,
    '1.5 kg': 3,
    '2 kg': 4,
    '3 kg': 6
  }[form.weight];
  const price = customProduct ? customProduct.price * weightMultiplier - 99 * (weightMultiplier - 1) : 0;
  return <>
    <Head
      eyebrow="THE CAKE ATELIER"
      title="Design Your Dream Cake"
      sub="Personalize every layer: frosting, cake sponge, filling and final touches."
    />
    <section className="section container custom-grid">
      <div className="custom-preview">
        <img
          src="https://images.unsplash.com/photo-1535254973040-607b474cb50d?w=1100&auto=format&fit=crop"
          alt="Custom cake inspiration"
        />
        <div className="preview-card">
          <span className="eyebrow">YOUR SIGNATURE CREATION</span>
          <h2>{form.cream} Cream <i>+</i> {form.sponge} Sponge</h2>
          <p>Inside: {form.filling}</p>
          <div className="preview-chips">
            <span>
              {form.weight}
            </span>
            <span>
              {form.shape}
            </span>
            <span>100% Eggless</span>
          </div>
          <div className="preview-price">Estimated cake price <strong>
              {cash(price)}
            </strong></div>
          <p className="tiny">Illustrative starting price. Final design requests are subject to shop confirmation.</p>
        </div>
      </div>
      <form
        className="form-card"
        onSubmit={e => {
        e.preventDefault();
        if (!customProduct) return setNotice('Menu is still loading.');
        add(customProduct, form);
      }}
      >
        <div className="form-heading">
          <CakeSlice size={22} />
          <div>
            <h2>Craft Your Perfect Cake</h2>
            <p>Thoughtful details for a one-of-a-kind celebration.</p>
          </div>
        </div>
        {[['cream', '1. Outer Cream / Frosting'], ['sponge', '2. Cake Sponge / Bread Base'], ['filling', '3. Inner Filling'], ['weight', '4. Cake Weight'], ['shape', '5. Cake Shape']].map(([k, label]) => <label className="field" key={k}>
          <span>
            {label}
          </span>
          <select value={form[k]} onChange={e => update(k, e.target.value)}>
            {choices[k].map(s => <option key={s}>
              {s}
            </option>)}
          </select>
        </label>)}
        <label className="field">
          <span>6. Message on the Cake</span>
          <input
            maxLength="90"
            value={form.cakeMessage}
            onChange={e => update('cakeMessage', e.target.value)}
            placeholder="Happy Birthday..."
          />
        </label>
        <label className="field">
          <span>Design / Decoration Instructions</span>
          <textarea
            value={form.designNotes}
            maxLength="1000"
            onChange={e => update('designNotes', e.target.value)}
            placeholder="Theme, colours, toppers and other special requests"
          />
        </label>
        <label className="field">
          <span>Reference Cake Design Photo (JPEG / PNG / WEBP, max 5 MB)</span>
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp"
            onChange={e => upload(e.target.files?.[0])}
          />
          {form.referenceImageUrl && <small>✓ Photo uploaded successfully</small>}
        </label>
        <div className="notice-box">Your cream and sponge are separate choices. For example, choose <strong>Vanilla Cream</strong> and <strong>Chocolate Sponge</strong> together.</div>
        <div className="form-submit">
          <div>
            <small>Estimated Starting Price</small>
            <strong>
              {cash(price)}
            </strong>
          </div>
          <button disabled={uploading} className="dark-button">{uploading ? "Uploading..." : "Add to Bag"} <ArrowRight size={17} /></button>
        </div>
      </form>
    </section>
  </>;
}

function Membership() {
  const {
      user,
      setNotice
    } = useShop(),
    [loading, setLoading] = useState(false),
    [name, setName] = useState(user?.name || ''),
    [email, setEmail] = useState(user?.email || ''),
    [phone, setPhone] = useState(user?.phone || '');
  const start = async e => {
    e.preventDefault();
    if (!user?.phoneVerified || user?.authProvider !== 'CUSTOMER_PASSWORD') return setNotice('Sign in with a verified mobile number first.');
    setLoading(true);
    try {
      const data = await api('/subscriptions/start', {
        method: 'POST',
        body: {
          name,
          email,
          phone
        }
      });
      if (!window.Razorpay) {
        await new Promise((resolve, reject) => {
          const s = document.createElement('script');
          s.src = 'https://checkout.razorpay.com/v1/checkout.js';
          s.onload = resolve;
          s.onerror = reject;
          document.head.appendChild(s);
        });
      }
      const rz = new window.Razorpay({
        key: data.razorpayKeyId,
        subscription_id: data.subscriptionId,
        name: 'PM Bakery & Sons',
        description: 'PM Bakery Club · ₹299/month',
        prefill: {
          name,
          email,
          contact: phone
        },
        handler: () => setNotice('Payment submitted. Membership activates after Razorpay webhook confirmation.')
      });
      rz.open();
    } catch (e) {
      setNotice(e.message);
    } finally {
      setLoading(false);
    }
  };
  return <>
    <section className="club-hero">
      <div className="container club-layout">
        <div>
          <div className="eyebrow cream">♛ THE EXCLUSIVE REWARDS EXPERIENCE</div>
          <h1>The PM Bakery <em>Club.</em></h1>
          <p>A little extra sweetness, every single month. Your favourite celebrations, now even more rewarding.</p>
          <div className="club-price">₹299 <span>/ Month</span></div>
          <div className="club-benefits">
            <span>✦ 15% off all eligible orders</span>
            <span>✦ Exclusive member account</span>
            <span>✦ Discount applied at checkout</span>
            <span>✦ Membership status tracking</span>
          </div>
          <a className="gold-button" href="#subscribe">Become a Member <ArrowRight size={17} /></a>
        </div>
        <div className="club-photo">
          <img src={cakeImg} alt="Premium chocolate cake" />
          <div className="club-crown"><Crown size={40} />15% OFF</div>
        </div>
      </div>
    </section>
    <section className="section container">
      <SectionTitle eyebrow="YOUR MEMBERSHIP MATH" title="Your Savings at a Glance" />
      <div className="math-box">
        <div>
          <span>Example monthly cake & food spending</span>
          <strong>₹2,500</strong>
        </div>
        <div>
          <span>15% member discount</span>
          <strong className="positive">−₹375</strong>
        </div>
        <div>
          <span>Membership fee</span>
          <strong>₹299</strong>
        </div>
        <div className="math-total">
          <span>Net monthly savings</span>
          <strong className="positive">₹76</strong>
        </div>
      </div>
      <p className="muted centered">Break-even spending is approximately ₹1,994 per month, assuming all orders qualify.</p>
      <div className="subscribe-grid" id="subscribe">
        <div>
          <h2>Unlock Your Member Benefits</h2>
          <p>Complete the secure subscription checkout to unlock your discount. Your membership only becomes active after the payment provider confirms it.</p>
          <div className="notice-box"><ShieldCheck size={20} />Payments are processed by Razorpay. We do not collect or store your card details.</div>
        </div>
        <form className="form-card" onSubmit={start}>
          <h3>Join the PM Bakery Club</h3>
          <label className="field">
            <span>Full Name</span>
            <input required value={name} onChange={e => setName(e.target.value)} />
          </label>
          <label className="field">
            <span>Email Address (optional)</span>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)} />
          </label>
          <label className="field">
            <span>Mobile Number</span>
            <input required value={phone} onChange={e => setPhone(e.target.value)} minLength="10" />
          </label>
          <button disabled={loading} className="dark-button stretch">{loading ? 'Connecting to Razorpay...' : 'Subscribe · ₹299/month'} <ArrowRight size={16} /></button>
          <p className="tiny">Configure a real ₹299 monthly plan and webhook before enabling purchases. Renewal and cancellation rules are controlled by the payment gateway.</p>
        </form>
      </div>
    </section>
  </>;
}

function Cart() {
  const {
      cart,
      qty,
      setCart,
      user,
      setNotice
    } = useShop(),
    [form, setForm] = useState({
      customerName: user?.name || '',
      phone: user?.phone || '',
      email: user?.email || '',
      method: 'PICKUP',
      address: '',
      requestedDate: '',
      requestedTime: '',
      notes: ''
    }),
    [busy, setBusy] = useState(false);
  const navigate = useNavigate();
  const change = (k, v) => setForm(f => ({
    ...f,
    [k]: v
  }));
  const subtotal = cart.reduce((s, x) => s + x.quantity * (x.options ? customPrice(x) : x.price), 0);
  const submit = async e => {
    e.preventDefault();
    if (!cart.length) return setNotice('Your shopping bag is empty');
    setBusy(true);
    try {
      const payload = {
        ...form,
        items: cart.map(c => ({
          productId: c.productId,
          quantity: c.quantity,
          ...(c.options || {})
        }))
      };
      const saved = await api('/orders', {
        method: 'POST',
        body: payload
      });
      setCart([]);
      sessionStorage.setItem('pm_last_order', JSON.stringify(saved));
      navigate('/order-success', {
        state: {
          order: saved
        }
      });
    } catch (e) {
      setNotice(e.message);
    } finally {
      setBusy(false);
    }
  };
  return <>
    <Head
      eyebrow="YOUR SWEET SELECTION"
      title="Your Cart & Checkout"
      sub="Your celebration is just a few details away."
    />
    <section className="section container checkout-grid">
      <div>
        <div className="form-card">
          <h2>01 · Your Bag</h2>
          {!cart.length ? <div className="empty-state">
            <ShoppingBag size={38} />
            <h3>Your bag is waiting for something sweet.</h3>
            <Link className="gold-button" to="/cakes">Browse Cakes</Link>
          </div> : cart.map(x => <div className="cart-line" key={x.key}>
            <img src={x.imageUrl || cakeImg} alt={x.name} />
            <div>
              <h3>
                {x.name}
              </h3>
              {x.options && <p>{x.options.cream} cream · {x.options.sponge} sponge · {x.options.filling} · {x.options.weight}</p>}
              <strong>
                {cash(x.options ? customPrice(x) : x.price)}
              </strong>
            </div>
            <div className="quantity">
              <button aria-label="Decrease" onClick={() => qty(x.key, -1)}>
                <Minus size={14} />
              </button>
              {x.quantity}
              <button aria-label="Increase" onClick={() => qty(x.key, 1)}>
                <Plus size={14} />
              </button>
            </div>
          </div>)}
        </div>
        <form className="form-card customer-form" id="checkout-form" onSubmit={submit}>
          <h2>02 · Your Details</h2>
          <p className="muted">Guest checkout is available; a customer account is optional.</p>
          <div className="two-fields">
            <label className="field">
              <span>Full Name *</span>
              <input required value={form.customerName} onChange={e => change('customerName', e.target.value)} />
            </label>
            <label className="field">
              <span>Phone Number *</span>
              <input
                required
                value={form.phone}
                onChange={e => change('phone', e.target.value)}
                minLength="10"
                placeholder="+91 98765 43210"
              />
            </label>
          </div>
          <label className="field">
            <span>Email Address (optional)</span>
            <input type="email" value={form.email} onChange={e => change('email', e.target.value)} />
          </label>
          <label className="field">
            <span>Pickup or Delivery *</span>
            <select value={form.method} onChange={e => change('method', e.target.value)}>
              <option value="PICKUP">Shop Pickup</option>
              <option value="DELIVERY">Home Delivery</option>
            </select>
          </label>
          {form.method === 'DELIVERY' && <label className="field">
            <span>Delivery Address *</span>
            <textarea
              required
              value={form.address}
              onChange={e => change('address', e.target.value)}
              placeholder="House number, street, landmark, city and PIN"
            />
          </label>}
          <div className="two-fields">
            <label className="field">
              <span>Required Date *</span>
              <input
                type="date"
                required
                min={new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().split('T')[0]}
                value={form.requestedDate}
                onChange={e => change('requestedDate', e.target.value)}
              />
            </label>
            <label className="field">
              <span>Required Time *</span>
              <input
                type="time"
                required
                value={form.requestedTime}
                onChange={e => change('requestedTime', e.target.value)}
              />
            </label>
          </div>
          <label className="field">
            <span>Special Instructions</span>
            <textarea
              value={form.notes}
              onChange={e => change('notes', e.target.value)}
              placeholder="Candles, cutlery, spice level, pickup instructions..."
            />
          </label>
          <div className="notice-box">The bakery will confirm availability and your preferred pickup/delivery time. Payment collection is not enabled at this stage.</div>
        </form>
      </div>
      <aside className="summary-card">
        <h2>Order Summary</h2>
        <div className="summary-row">
          <span>Subtotal</span>
          <strong>
            {cash(subtotal)}
          </strong>
        </div>
        <div className="summary-row">
          <span>Membership discount</span>
          <span>Calculated by server</span>
        </div>
        <div className="summary-row total">
          <span>Estimated before discount</span>
          <strong>
            {cash(subtotal)}
          </strong>
        </div>
        <p className="tiny">Active PM Club membership is verified against your signed-in account on the backend; 15% is applied to the final order automatically. Delivery fee is not included.</p>
        <button disabled={!cart.length || busy} form="checkout-form" className="dark-button stretch">{busy ? 'Saving order...' : 'Place Order · Pay at Bakery'} <ArrowRight size={17} /></button>
        <Link className="subtle-link" to="/membership"><Crown size={17} /> Discover PM Club Membership</Link>
      </aside>
    </section>
  </>;
}

function customPrice(x) {
  const w = {
    '0.5 kg': 1,
    '1 kg': 2,
    '1.5 kg': 3,
    '2 kg': 4,
    '3 kg': 6
  }[x.options.weight] || 1;
  return x.price * w - 99 * (w - 1);
}

function OrderSuccess() {
  const state = useLocation().state;
  const o = state?.order || JSON.parse(sessionStorage.getItem('pm_last_order') || 'null');
  if (!o) return <Navigate to="/tracking" />;
  return <section className="section container success-page">
    <div className="success-icon">
      <CheckCircle2 size={48} />
    </div>
    <span className="eyebrow">ORDER SUCCESSFULLY RECORDED</span>
    <h1>Thank you for your order!</h1>
    <p>Your request has been sent to PM Bakery & Sons. The bakery will confirm the details and required time.</p>
    <div className="receipt">
      <div>
        <span>Order Number</span>
        <strong>
          {o.orderNumber}
        </strong>
      </div>
      <div>
        <span>Requested</span>
        <strong>{o.requestedDate} · {o.requestedTime}</strong>
      </div>
      <div>
        <span>Total</span>
        <strong>
          {cash(o.total)}
        </strong>
      </div>
      <div>
        <span>Status</span>
        <strong>
          {o.status}
        </strong>
      </div>
    </div>
    <p className="muted">Save your order number and phone number to track your order. No online payment has been charged.</p>
    <Link className="dark-button" to="/tracking">Track Your Order <ArrowRight size={16} /></Link>
  </section>;
}

function Tracking() {
  const [o, setO] = useState(null),
    [number, setNumber] = useState(''),
    [phone, setPhone] = useState(''),
    [busy, setBusy] = useState(false),
    {
      setNotice
    } = useShop();
  const submit = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      setO(await api('/orders/track', {
        method: 'POST',
        body: {
          orderNumber: number,
          phone
        }
      }));
    } catch (e) {
      setO(null);
      setNotice(e.message);
    } finally {
      setBusy(false);
    }
  };
  const stages = ['PENDING', 'CONFIRMED', 'PREPARING', 'READY', 'COMPLETED'];
  return <>
    <Head
      eyebrow="FOLLOW THE HAPPINESS"
      title="Track Your Order"
      sub="From placing the order to your special moment — follow every step."
    />
    <section className="section container tracking-layout">
      <form className="form-card track-form" onSubmit={submit}>
        <h2>Find Your Order</h2>
        <label className="field">
          <span>Order Number</span>
          <input value={number} onChange={e => setNumber(e.target.value)} required placeholder="PM-000001" />
        </label>
        <label className="field">
          <span>Phone Number Used at Checkout</span>
          <input value={phone} onChange={e => setPhone(e.target.value)} required placeholder="9876543210" />
        </label>
        <button disabled={busy} className="dark-button stretch">{busy ? 'Searching...' : 'Track Order'} <ArrowRight size={16} /></button>
      </form>
      <div className="form-card tracking-panel">
        <h2>
          {o ? 'Order ' + o.orderNumber : 'Your Order Journey'}
        </h2>
        {o ? <>
          <p className="status-badge">
            {o.status}
          </p>
          <div className="timeline">
            {stages.map((s, i) => <div key={s} className={stages.indexOf(o.status) >= i ? 'done' : ''}>
              <div className="step-dot">
                {stages.indexOf(o.status) >= i ? '✓' : i + 1}
              </div>
              <div>
                <strong>
                  {{
                    PENDING: 'Order Placed',
                    CONFIRMED: 'Confirmed by Bakery',
                    PREPARING: 'Being Prepared',
                    READY: 'Ready for Pickup / Delivery',
                    COMPLETED: 'Completed'
                  }[s]}
                </strong>
                <small>
                  {stages.indexOf(o.status) >= i ? 'Completed or current' : 'Upcoming'}
                </small>
              </div>
            </div>)}
          </div>
          <div className="summary-row">
            <span>Requested Time</span>
            <strong>{o.requestedDate} {o.requestedTime}</strong>
          </div>
          <div className="summary-row">
            <span>Total</span>
            <strong>
              {cash(o.total)}
            </strong>
          </div>
        </> : <div className="empty-state">
          <Package size={44} />
          <p>Enter your order number and phone to securely retrieve the order status.</p>
        </div>}
      </div>
    </section>
  </>;
}

function Account() {
  const {
      user,
      setUser,
      setNotice
    } = useShop(),
    [mode, setMode] = useState('login'),
    [fields, setFields] = useState({
      phone: '',
      email: '',
      name: '',
      password: '',
      confirmPassword: '',
      currentPassword: '',
      otp: ''
    }),
    [challenge, setChallenge] = useState(null),
    [grant, setGrant] = useState(null),
    [busy, setBusy] = useState(false),
    [orders, setOrders] = useState([]),
    [seconds, setSeconds] = useState(0);
  const change = (k, v) => setFields(o => ({
    ...o,
    [k]: v
  }));
  const selectMode = m => {
    setMode(m);
    setChallenge(null);
    setGrant(null);
    setFields({
      phone: '',
      email: '',
      name: '',
      password: '',
      confirmPassword: '',
      currentPassword: '',
      otp: ''
    });
  };
  const signout = () => {
    logout();
    setUser(null);
    setOrders([]);
    selectMode('login');
  };
  useEffect(() => {
    if (user) {
      api('/auth/me').catch(() => {
        logout();
        setUser(null);
      });
      api('/orders/mine').then(setOrders).catch(() => {});
    }
  }, [user]);
  useEffect(() => {
    if (seconds > 0) {
      const t = setTimeout(() => setSeconds(s => s - 1), 1000);
      return () => clearTimeout(t);
    }
  }, [seconds]);
  const post = (path, body) => api('/auth/' + path, {
    method: 'POST',
    body
  });
  const phone = mode === 'change-password' ? user?.phone : fields.phone;
  const accept = d => {
    storeAuth(d);
    setUser(currentUser());
    selectMode('login');
    setNotice('Welcome to PM Bakery & Sons!');
  };
  const send = async () => {
    const body = {
      phone,
      ...(['change-password', 'link-phone'].includes(mode) ? {
        currentPassword: fields.currentPassword
      } : {})
    };
    const d = await post(mode + '/send-otp', body);
    setChallenge(d.challengeId);
    setSeconds(d.resendAfterSeconds);
    change('otp', '');
    change('currentPassword', '');
    setNotice('If eligible, a code has been requested. In local mode, check the backend console.');
  };
  const submit = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      if (['login', 'admin', 'legacy'].includes(mode)) {
        accept(await post(mode === 'login' ? 'login' : mode + '/login', mode === 'login' ? {
          phone,
          password: fields.password
        } : {
          email: fields.email,
          password: fields.password
        }));
        return;
      }
      if (!challenge) {
        await send();
        return;
      }
      if (!grant) {
        const d = await post(mode + '/verify-otp', {
          phone,
          challengeId: challenge,
          otp: fields.otp
        });
        setGrant(d.verificationToken);
        change('otp', '');
        return;
      }
      if (mode !== 'link-phone' && fields.password !== fields.confirmPassword) throw new Error('Passwords do not match');
      const body = {
        phone,
        verificationToken: grant,
        password: fields.password,
        confirmPassword: fields.confirmPassword,
        ...(mode === 'signup' ? {
          name: fields.name,
          email: fields.email
        } : {})
      };
      const d = await post(mode + (mode === 'forgot-password' ? '/reset' : '/complete'), body);
      if (mode === 'signup' || mode === 'link-phone') accept(d);else {
        signout();
        setNotice('Password updated. Sign in with your new password.');
      }
    } catch (e) {
      setNotice(e.message);
    } finally {
      setBusy(false);
    }
  };
  const field = (k, label, type = 'text', extra = {}) => <label className="field">
    <span>
      {label}
    </span>
    <input
      type={type}
      required={k !== 'email' || ['admin', 'legacy'].includes(mode)}
      value={fields[k]}
      onChange={e => change(k, e.target.value)}
      {...extra}
    />
  </label>;
  const flow = !['login', 'admin', 'legacy'].includes(mode);
  const form = <form className="form-card" onSubmit={submit}><h2>
      {{
        login: 'Customer sign in',
        admin: 'Owner sign in',
        legacy: 'Existing email account',
        signup: 'Create your account',
        'forgot-password': 'Reset password',
        'change-password': 'Change password',
        'link-phone': 'Verify your mobile'
      }[mode]}
    </h2>
 {!user && <div className="filters">
      {[['login', 'Sign in'], ['signup', 'Sign up'], ['forgot-password', 'Forgot password'], ['admin', 'Owner'], ['legacy', 'Existing email account']].map(([m, label]) => <button
                                                                                                                                                                             type="button"
                                                                                                                                                                             key={m}
                                                                                                                                                                             disabled={busy}
                                                                                                                                                                             className={mode === m ? 'selected' : ''}
                                                                                                                                                                             onClick={() => selectMode(m)}
                                                                                                                                                                           >
        {label}
      </button>)}
    </div>}
 {!flow ? <>
      {mode === 'login' ? field('phone', 'Mobile number', 'tel', {
        autoComplete: 'tel'
      }) : field('email', 'Email', 'email')}
      {field('password', 'Password', 'password', {
        autoComplete: 'current-password'
      })}
    </> : <>
      {!challenge ? <>
        {mode === 'change-password' ? <p>Code will be sent to your verified mobile number.</p> : field('phone', 'Mobile number', 'tel', {
          autoComplete: 'tel'
        })}
        {['change-password', 'link-phone'].includes(mode) && field('currentPassword', 'Current password', 'password', {
          autoComplete: 'current-password'
        })}
      </> : !grant ? <>
        {field('otp', 'Six-digit OTP', 'text', {
          pattern: '[0-9]{6}',
          maxLength: 6,
          inputMode: 'numeric',
          autoComplete: 'one-time-code'
        })}
        <p className="muted">Code expires in five minutes. If needed, restart to request another code.</p>
      </> : <>
        {mode === 'signup' && <>
          {field('name', 'Full name', 'text', {
            maxLength: 100
          })}
          {field('email', 'Email (optional)', 'email')}
        </>}
        {mode !== 'link-phone' && <>
          {field('password', 'New password', 'password', {
            minLength: 8,
            autoComplete: 'new-password'
          })}
          {field('confirmPassword', 'Confirm password', 'password', {
            minLength: 8,
            autoComplete: 'new-password'
          })}
          <p className="muted">At least 8 characters, at most 72 UTF-8 bytes.</p>
        </>}
      </>}
      {challenge && <button
                      type="button"
                      disabled={busy || seconds > 0}
                      className="small-action"
                      onClick={() => selectMode(mode)}
                    >
        {seconds > 0 ? `Restart in ${seconds}s` : 'Restart verification'}
      </button>}
    </>}
 <button className="dark-button stretch" disabled={busy || flow && !challenge && seconds > 0}>
      {busy ? 'Please wait…' : !flow ? 'Sign in' : !challenge ? 'Send OTP' : !grant ? 'Verify OTP' : mode === 'signup' ? 'Create account' : mode === 'link-phone' ? 'Link mobile' : 'Save new password'}
    </button></form>;
  if (user) return <>
    <Head
      eyebrow="MY PM BAKERY"
      title={'Welcome, ' + user.name}
      sub="Your orders and membership benefits."
    />
    <section className="section container account-layout">
      <div className="form-card">
        <h2>
          {user.name}
        </h2>
        <p>
          {user.phone || user.email}
        </p>
        <div className="side-actions">
          <Link to="/membership">PM Bakery Club</Link>
          <Link to="/tracking">Track a purchase</Link>
          {user.role === 'ADMIN' ? <Link to="/admin">Owner dashboard</Link> : <button onClick={() => selectMode(user.authProvider === 'LEGACY_PASSWORD' ? 'link-phone' : 'change-password')}>
            {user.authProvider === 'LEGACY_PASSWORD' ? 'Verify mobile number' : 'Change password'}
          </button>}
          <button onClick={signout}>Sign out</button>
        </div>
      </div>
      <div className="form-card">
        <h2>My recent orders</h2>
        {orders.map(o => <div key={o.id} className="summary-row">
          <strong>
            {o.orderNumber}
          </strong>
          <span>{o.status} · {cash(o.total)}</span>
        </div>)}
      </div>
      {['change-password', 'link-phone'].includes(mode) && form}
    </section>
  </>;
  return <>
    <Head
      eyebrow="WELCOME TO THE FAMILY"
      title="Your PM Bakery Account"
      sub="Secure mobile sign-in and guest checkout."
    />
    <section className="section container login-layout">
      <div className="login-art">
        <img src={cakeImg} alt="Chocolate cake" />
        <h2>Always a little sweeter together.</h2>
      </div>
      {form}
    </section>
  </>;
}

function About() {
  return <>
    <Head
      eyebrow="OUR HEART, YOUR CELEBRATIONS"
      title="A Little Love in Every Layer."
      sub="Welcome to PM Bakery & Sons — where delicious memories are made."
    />
    <section className="section container about-grid">
      <div>
        <span className="eyebrow">THE STORY OF PM BAKERY & SONS</span>
        <h2>Made with care.<br /><em>Shared with love.</em></h2>
        <p>We specialize in delicious 100% eggless celebration cakes, created for birthdays and other memorable occasions. Our customers can pick their favourite cake flavour, sponge base and inner filling to create something completely personal.</p>
        <p>Our fast-food corner also serves hot momos and flavourful chowmein — perfect for treating yourself any day of the week.</p>
        <p className="muted">Replace this introduction with your actual shop history, founding date and family story before launching.</p>
      </div>
      <img src="https://images.unsplash.com/photo-1483695028939-5bb13f8648b0?w=900" alt="Bakery treats" />
    </section>
    <div className="feature-strip">
      <div><Leaf /> 100% Eggless</div>
      <div><CakeSlice /> Custom Creations</div>
      <div><Utensils /> Fast Food Corner</div>
      <div><Heart /> Made with Love</div>
    </div>
  </>;
}

function Contact() {
  const {
    setNotice
  } = useShop();
  return <>
    <Head
      eyebrow="WE WOULD LOVE TO HEAR FROM YOU"
      title="Contact & Visit"
      sub="Every memorable celebration starts with a conversation."
    />
    <section className="section container contact-grid">
      <div className="form-card">
        <h2>Visit Our Bakery</h2>
        <div className="contact-row">
          <MapPin />
          <span>
            <strong>Our Address</strong>
            <small>Owner to provide full shop address</small>
          </span>
        </div>
        <div className="contact-row">
          <Phone />
          <span>
            <strong>Phone & WhatsApp</strong>
            <small>Owner to configure business number</small>
          </span>
        </div>
        <div className="contact-row">
          <Clock />
          <span>
            <strong>Shop Timings</strong>
            <small>Owner to set opening hours</small>
          </span>
        </div>
        <div className="notice-box">This project deliberately does not include an invented address, working phone number or map pin.</div>
      </div>
      <form
        className="form-card"
        onSubmit={e => {
        e.preventDefault();
        setNotice('Enquiry form preview: connect a verified contact destination before accepting enquiries.');
      }}
      >
        <h2>Send an Enquiry</h2>
        <label className="field">
          <span>Your Name</span>
          <input required />
        </label>
        <label className="field">
          <span>Contact Email</span>
          <input type="email" required />
        </label>
        <label className="field">
          <span>Message</span>
          <textarea required rows="5" />
        </label>
        <button className="dark-button stretch">Preview Enquiry</button>
        <p className="tiny">The enquiry form is a UI placeholder, not connected to email.</p>
      </form>
    </section>
  </>;
}

function Admin() {
  const {
      user,
      products,
      setProducts,
      setNotice
    } = useShop(),
    [orders, setOrders] = useState([]),
    [subs, setSubs] = useState([]),
    [tab, setTab] = useState('orders'),
    [edit, setEdit] = useState(null),
    [busy, setBusy] = useState(false);
  const fetchData = () => {
    api('/admin/orders').then(setOrders).catch(e => setNotice(e.message));
    api('/admin/subscriptions').then(setSubs).catch(() => {});
    api('/admin/products').then(setProducts).catch(() => {});
  };
  useEffect(() => {
    if (user?.role === 'ADMIN') fetchData();
  }, [user]);
  const updateStatus = async (o, status) => {
    try {
      await api('/admin/orders/' + o.id + '/status', {
        method: 'PATCH',
        body: {
          status
        }
      });
      fetchData();
      setNotice('Order status updated');
    } catch (e) {
      setNotice(e.message);
    }
  };
  const saveProduct = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      await api('/admin/products' + (edit.id ? '/' + edit.id : ''), {
        method: edit.id ? 'PUT' : 'POST',
        body: {
          ...edit,
          price: Number(edit.price)
        }
      });
      setEdit(null);
      fetchData();
      setNotice('Product saved');
    } catch (e) {
      setNotice(e.message);
    } finally {
      setBusy(false);
    }
  };
  if (!user || user.role !== 'ADMIN') return <>
    <Head
      eyebrow="OWNER-ONLY AREA"
      title="Management Login Required"
      sub="This dashboard is secured and only accessible to the bakery owner."
    />
    <section className="section container centered">
      <p>Sign in with your configured owner credentials to manage products and orders.</p>
      <Link className="dark-button" to="/account">Owner Sign In <ArrowRight size={16} /></Link>
    </section>
  </>;
  return <>
    <section className="admin-heading">
      <div className="container">
        <p className="eyebrow cream">PRIVATE OWNER PORTAL</p>
        <h1>Bakery Management Dashboard</h1>
        <p>Manage customer orders, cake products and subscriptions.</p>
      </div>
    </section>
    <section className="section container">
      <div className="stat-grid">
        <div>
          <span>Customer Orders</span>
          <strong>
            {orders.length}
          </strong>
          <small>Most recent 100</small>
        </div>
        <div>
          <span>Products</span>
          <strong>
            {products.length}
          </strong>
          <small>Menu items</small>
        </div>
        <div>
          <span>Membership Records</span>
          <strong>
            {subs.length}
          </strong>
          <small>Latest 100</small>
        </div>
        <div>
          <span>New Orders</span>
          <strong>
            {orders.filter(o => o.status === 'PENDING').length}
          </strong>
          <small>Awaiting confirmation</small>
        </div>
      </div>
      <div className="admin-tabs">
        {['orders', 'products', 'memberships'].map(t => <button key={t} className={tab === t ? 'selected' : ''} onClick={() => setTab(t)}>
          {t.charAt(0).toUpperCase() + t.slice(1)}
        </button>)}
        <button onClick={fetchData}>↻ Refresh</button>
      </div>
      {tab === 'orders' && <div className="form-card">
        <h2>Recent Orders</h2>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Order ID</th>
                <th>Customer</th>
                <th>Phone</th>
                <th>Details</th>
                <th>Requested</th>
                <th>Amount</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {orders.map(o => <tr key={o.id}>
                <td>
                  {o.orderNumber}
                </td>
                <td>
                  {o.customerName}
                </td>
                <td>
                  {o.phone}
                </td>
                <td className="order-items-cell">
                  {o.items?.map(i => <div key={i.id}>{i.quantity} × {i.productName}{i.sponge && <small className="block">{i.cream} cream / {i.sponge} sponge / {i.filling} / {i.weight}</small>}{i.cakeMessage && <small className="block">Message: {i.cakeMessage}</small>}{i.referenceImageUrl && <a
                                                                                                                                                                                                                                                                                                      className="block"
                                                                                                                                                                                                                                                                                                      target="_blank"
                                                                                                                                                                                                                                                                                                      rel="noopener noreferrer"
                                                                                                                                                                                                                                                                                                      href={(import.meta.env.VITE_API_URL || "") + i.referenceImageUrl}
                                                                                                                                                                                                                                                                                                    >View reference image</a>}</div>)}
                  {o.address && <small className="block">Address: {o.address}</small>}
                  {o.notes && <small className="block">Notes: {o.notes}</small>}
                </td>
                <td>
                  {o.requestedDate}
                  <small className="block">{o.requestedTime} · {o.method}</small>
                </td>
                <td>
                  {cash(o.total)}
                </td>
                <td>
                  <select className="status-select" value={o.status} onChange={e => updateStatus(o, e.target.value)}>
                    {['PENDING', 'CONFIRMED', 'PREPARING', 'READY', 'COMPLETED', 'CANCELLED'].map(s => <option key={s}>
                      {s}
                    </option>)}
                  </select>
                </td>
              </tr>)}
            </tbody>
          </table>
        </div>
        {!orders.length && <p className="muted">No orders yet.</p>}
      </div>}
      {tab === 'products' && <div className="form-card">
        <div className="between">
          <h2>Manage Menu</h2>
          <button
            className="dark-button"
            onClick={() => setEdit({
            name: '',
            description: '',
            price: 99,
            category: 'CAKE',
            imageUrl: '',
            active: true,
            featured: false,
            customizable: false
          })}
          ><PlusCircle size={16} /> Add Product</button>
        </div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Product</th>
                <th>Category</th>
                <th>Price</th>
                <th>Available</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {products.map(p => <tr key={p.id}>
                <td>
                  {p.name}
                </td>
                <td>
                  {p.category}
                </td>
                <td>
                  {cash(p.price)}
                </td>
                <td>
                  {p.active ? 'Yes' : 'No'}
                </td>
                <td>
                  <button className="small-action" onClick={() => setEdit({
                    ...p
                  })}>Edit</button>
                </td>
              </tr>)}
            </tbody>
          </table>
        </div>
      </div>}
      {tab === 'memberships' && <div className="form-card">
        <h2>Membership Records</h2>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Customer</th>
                <th>Phone</th>
                <th>Subscription ID</th>
                <th>Status</th>
                <th>Valid Until</th>
              </tr>
            </thead>
            <tbody>
              {subs.map(s => <tr key={s.id}>
                <td>
                  {s.customerName}
                </td>
                <td>
                  {s.phone}
                </td>
                <td>
                  {s.providerSubscriptionId || 'Pending'}
                </td>
                <td>
                  {s.status}
                </td>
                <td>
                  {s.activeUntil || 'Awaiting payment'}
                </td>
              </tr>)}
            </tbody>
          </table>
        </div>
      </div>}
    </section>
    {edit && <div className="modal-backdrop" onClick={() => setEdit(null)}>
      <form className="edit-modal" onSubmit={saveProduct} onClick={e => e.stopPropagation()}>
        <div className="between">
          <h2>
            {edit.id ? 'Edit Product' : 'Add New Product'}
          </h2>
          <button type="button" className="icon-btn" onClick={() => setEdit(null)}>
            <X />
          </button>
        </div>
        {[['name', 'Product Name'], ['description', 'Description'], ['price', 'Price in INR'], ['imageUrl', 'Product Image URL']].map(([k, label]) => <label className="field" key={k}>
          <span>
            {label}
          </span>
          <input
            required={k === 'name' || k === 'price'}
            type={k === 'price' ? 'number' : 'text'}
            value={edit[k] || ''}
            onChange={e => setEdit(x => ({
            ...x,
            [k]: e.target.value
          }))}
          />
        </label>)}
        <label className="field">
          <span>Category</span>
          <select
            value={edit.category}
            onChange={e => setEdit(x => ({
            ...x,
            category: e.target.value
          }))}
          >
            <option value="CAKE">CAKE</option>
            <option value="FAST_FOOD">FAST_FOOD</option>
          </select>
        </label>
        {['active', 'featured', 'customizable'].map(k => <label className="check-line" key={k}>
          <input
            type="checkbox"
            checked={edit[k]}
            onChange={e => setEdit(x => ({
            ...x,
            [k]: e.target.checked
          }))}
          />
          {k}
        </label>)}
        <button disabled={busy} className="dark-button stretch">
          {busy ? 'Saving...' : 'Save Product'}
        </button>
      </form>
    </div>}
  </>;
}

function App() {
  const {
    notice
  } = useShop();
  const l = useLocation();
  useEffect(() => {
    window.scrollTo({
      top: 0,
      behavior: 'smooth'
    });
  }, [l.pathname]);
  return <>
    <Header />
    <main>
      <AnimatePresence mode="wait">
        <Page>
          <Routes location={l} key={l.pathname}>
            <Route path="/" element={<Home />} />
            <Route path="/cakes" element={<Catalog kind="CAKE" />} />
            <Route path="/fast-food" element={<Catalog kind="FAST_FOOD" />} />
            <Route path="/customize" element={<Customize />} />
            <Route path="/membership" element={<Membership />} />
            <Route path="/cart" element={<Cart />} />
            <Route path="/order-success" element={<OrderSuccess />} />
            <Route path="/tracking" element={<Tracking />} />
            <Route path="/account" element={<Account />} />
            <Route path="/about" element={<About />} />
            <Route path="/contact" element={<Contact />} />
            <Route path="/admin" element={<Admin />} />
            <Route path="*" element={<Navigate to="/" />} />
          </Routes>
        </Page>
      </AnimatePresence>
    </main>
    <Footer />
    {notice && <div className="toast" role="status">
      {notice}
    </div>}
  </>;
}
createRoot(document.getElementById('root')).render(<BrowserRouter>
    <ShopProvider>
      <App />
    </ShopProvider>
  </BrowserRouter>);
