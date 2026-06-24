package com.neuedu.hisweb.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.neuedu.hisweb.entity.Checkapply;
import com.neuedu.hisweb.mapper.CheckapplyMapper;
import com.neuedu.hisweb.service.ICheckapplyService;
import org.springframework.stereotype.Service;

@Service
public class CheckapplyServiceImpl extends ServiceImpl<CheckapplyMapper, Checkapply> implements ICheckapplyService {
}
